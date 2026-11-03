package mx.udg.cucei.proyectosmodulares.service;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.*;
import mx.udg.cucei.proyectosmodulares.enums.ModulePreevaluationStatus;
import mx.udg.cucei.proyectosmodulares.enums.ProjectFileStatus;
import mx.udg.cucei.proyectosmodulares.enums.ProjectModuleStatus;
import mx.udg.cucei.proyectosmodulares.enums.ProjectStatus;
import mx.udg.cucei.proyectosmodulares.exception.*;
import mx.udg.cucei.proyectosmodulares.integration.cloudFront.CloudFrontService;
import mx.udg.cucei.proyectosmodulares.integration.fileStorage.S3Service;
import mx.udg.cucei.proyectosmodulares.mapper.AccountMapper;
import mx.udg.cucei.proyectosmodulares.mapper.FileReviewMapper;
import mx.udg.cucei.proyectosmodulares.mapper.FilesMapper;
import mx.udg.cucei.proyectosmodulares.mapper.ModuleMapper;
import mx.udg.cucei.proyectosmodulares.mapper.PreevaluationCommentMapper;
import mx.udg.cucei.proyectosmodulares.mapper.ProjectMapper;
import mx.udg.cucei.proyectosmodulares.model.*;
import mx.udg.cucei.proyectosmodulares.model.Module;
import mx.udg.cucei.proyectosmodulares.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProjectService {
    // Project score = average module score (1-5), rescaled to 0-100.
    private static final BigDecimal MAX_MODULE_SCORE = BigDecimal.valueOf(5);
    private static final BigDecimal SCORE_SCALE_FACTOR = BigDecimal.valueOf(100);
    private static final int MAX_PAGE_SIZE = 50;

    private final ProjectRepository projectRepository;
    private final AccountRepository accountRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectEvaluatorRepository projectEvaluatorRepository;
    private final ProjectFileService projectFileService;
    private final AccountService accountService;
    private final ModuleService moduleService;
    private final ModuleRepository moduleRepository;
    private final FileTypeService fileTypeService;
    private final ProjectFileRepository projectFileRepository;
    private final FileReviewRepository fileReviewRepository;
    private final ProjectModulePreevaluationRepository projectModulePreevaluationRepository;
    private final ProjectModuleRepository projectModuleRepository;
    private final ProjectModuleEvaluationRepository projectModuleEvaluationRepository;
    private final PreevaluationCommentRepository preevaluationCommentRepository;
    private final PresentationSemesterService presentationSemesterService;
    private final ModuleQuestionRepository moduleQuestionRepository;
    private final S3Service s3Service;
    private final CloudFrontService cloudFrontService;
    private final NotificationService notificationService;

    // Evaluation is only allowed on the semester's evaluation_date; off while testing.
    @Value("${app.evaluation.enforce-date:false}")
    private boolean enforceEvaluationDate;

    // Preevaluation is only allowed between the previous semester's rollover and the day before
    // the evaluation date; off on stage while testing.
    @Value("${app.preevaluation.enforce-date:true}")
    private boolean enforcePreevaluationDate;

    public List<ProjectDto> getAllProjects() {
        return projectRepository.findAllProjectDtos();
    }

    public PageDto<ProjectDto> searchProjects(String name, String semester, String status, boolean ascending, int page, int size) {
        // Sorted by name, then id so projects with the same name don't shift between pages
        Sort sort = Sort.by(ascending ? Sort.Direction.ASC : Sort.Direction.DESC, "name").and(Sort.by("id"));
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE), sort);

        return PageDto.of(projectRepository.searchProjects(
                name == null ? "" : name.trim(),
                semester == null ? "" : semester,
                status == null ? "" : status,
                pageable
        ));
    }

    public ProjectDto getProject(int id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + id + " not found"));

        return ProjectMapper.projectToProjectDto(project);
    }

    public ProjectFilesDto getProjectFiles(int id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + id + " not found"));

        return ProjectMapper.projectToProjectFilesDto(project);
    }

    public ProjectMembersDto getProjectMembers(int id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + id + " not found"));

        return ProjectMapper.projectToProjectMembersDto(project);
    }

    public List<AccountDto> getProjectEvaluators(int id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + id + " not found"));

        return AccountMapper.projectEvaluatorsToAccountDto(project.getEvaluators());
    }

    @Transactional
    public ProjectDto createProject(CreateProjectDto projectDto, String userId) {
        Account student = accountRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Account " + userId + " not found"));

        // Check Student is not part of another project
        if (student.getProjectMembership() != null) {
            throw new ResourceNotAvailableException("Account " + userId + " is already a member of a project");
        }

        Account advisor = accountRepository.findById(projectDto.advisorId())
                .orElseThrow(() -> new ResourceNotFoundException("Advisor " + projectDto.advisorId() + " not found"));

        if (!accountService.isAdvisor(advisor)) throw new AccountNotEligibleException("Account " + advisor.getId() + " can't be chosen as an Advisor");
        if (!accountService.isAdvisorAvailable(advisor)) {
            throw new ResourceNotAvailableException("Advisor " + advisor.getId() + " isn't available");
        }

        Module aspectosGenerales = moduleService.getAspectosGeneralesModule();

        // Aspectos Generales is never offered as a choice on the frontend, it's always included.
        Set<Integer> selectedModuleIds = new HashSet<>(projectDto.modules());
        selectedModuleIds.add(aspectosGenerales.getId());

        if (!moduleService.areModulesValid(selectedModuleIds.stream().toList())) {
            throw new ResourceNotFoundException("Invalid Project Modules Provided");
        }
        // Every semester a project has to present at least one new module, Aspectos Generales doesn't count.
        if (selectedModuleIds.size() < 2) {
            throw new BadRequestException("At least one module besides Aspectos Generales must be selected");
        }

        PresentationSemester presentationSemester = presentationSemesterService.findOrCreateBySemester(PresentationSemesterService.getProjectRegistrationSemester());

        Project newProject = ProjectMapper.createProjectDtoToProject(projectDto, advisor, presentationSemester);
        List<ProjectFile> projectFiles = projectFileService.createDefaultProjectFiles(newProject);
        newProject.setFiles(projectFiles);
        projectRepository.save(newProject);

        ProjectMember membership = new ProjectMember();
        membership.setMember(student);
        membership.setProject(newProject);
        projectMemberRepository.save(membership);

        // Every module exists on every project - the ones the student didn't pick for this
        // semester are still attached, just as NA, so a future semester can pick them up.
        List<Module> allModules = moduleRepository.findAllByDeletedAtIsNull();

        List<ProjectModule> projectModules = allModules.stream().map(module -> {
            ProjectModule projectModule = new ProjectModule();
            projectModule.setProject(newProject);
            projectModule.setModule(module);
            boolean isSelected = selectedModuleIds.contains(module.getId());
            projectModule.setStatus(isSelected ? ProjectModuleStatus.REVISION : ProjectModuleStatus.NA);
            projectModule.setCreatedSemester(isSelected ? presentationSemester : null);
            projectModule.setEvaluationSemester(isSelected ? presentationSemester : null);
            return projectModule;
        }).collect(Collectors.toList());
        projectModuleRepository.saveAll(projectModules);

        notifyAdvisorAssigned(newProject, advisor);

        return ProjectMapper.projectToProjectDto(
                projectRepository.findById(newProject.getId()).orElseThrow(() -> new ResourceNotFoundException("Unable to create project"))
        );
    }

    @Transactional
    public ProjectDto updateProject(UpdateProjectDto projectDto, int projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project" + projectId + " not found"));

        if (projectDto.getName() != null) project.setName(projectDto.getName());
        if (projectDto.getDescription() != null) project.setDescription(projectDto.getDescription());

        if (projectDto.getPresentationSemester() != null) {
            if (project.getStatus() != ProjectStatus.REVISION) throw new ResourceNotAvailableException("Presentation Semester can't be modified for this project");
            if (!isPresentationSemesterValid(projectDto.getPresentationSemester())) throw new BadRequestException("Invalid Presentation Semester");

            if (projectDto.getAdvisorId() == null) throw new BadRequestException("Missing Advisor in the body of the request");
            Account advisor = accountRepository.findById(projectDto.getAdvisorId()).orElseThrow(() -> new ResourceNotFoundException("Account " + projectDto.getAdvisorId() + " doesn't exist"));
            if (!accountService.isAdvisor(advisor)) throw new AccountNotEligibleException("Account " + projectDto.getAdvisorId() + " can't be an Advisor");
            if (!accountService.isAdvisorAvailable(advisor)) throw new ResourceNotAvailableException("Account " + projectDto.getAdvisorId() + " is not available");

            PresentationSemester presentationSemester = presentationSemesterService.findOrCreateBySemester(projectDto.getPresentationSemester());
            project.setPresentationSemester(presentationSemester);
            boolean isNewAdvisor = project.getAdvisor() == null || !project.getAdvisor().getId().equals(advisor.getId());
            project.setAdvisor(advisor);
            if (isNewAdvisor) notifyAdvisorAssigned(project, advisor);
        }

        projectRepository.save(project);
        return ProjectMapper.projectToProjectDto(project);
    }

    /** ADMIN-only: sets the project status by hand, whatever its current status is. */
    @Transactional
    public ProjectDto updateProjectStatus(int projectId, UpdateProjectStatusDto statusDto) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " not found"));

        changeStatus(project, statusDto.status());

        // An ADMIN approving the project overrides the preevaluation: everything still
        // pending or not presented is approved along with it, unselected (NA) modules stay out.
        if (statusDto.status() == ProjectStatus.APROBADO) {
            List<ProjectModule> pendingModules = project.getModules().stream()
                    .filter(module -> module.getStatus() == ProjectModuleStatus.REVISION || module.getStatus() == ProjectModuleStatus.NP)
                    .collect(Collectors.toList());
            pendingModules.forEach(module -> module.setStatus(ProjectModuleStatus.APROBADO));
            projectModuleRepository.saveAll(pendingModules);
        }

        projectRepository.save(project);
        return ProjectMapper.projectToProjectDto(project);
    }

    @Transactional
    public ProjectModuleDto addProjectModule(int projectId, AddProjectModuleDto moduleDto) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " not found"));

        // CONDICIONADO projects have to fix their NP modules first, and COMPLETADO is sealed.
        // ATRASADO only happens once this window is closed, it's here so a late module still clears it.
        boolean canAddModules = project.getStatus() == ProjectStatus.REVISION
                || project.getStatus() == ProjectStatus.APROBADO
                || project.getStatus() == ProjectStatus.ATRASADO;
        if (!canAddModules) {
            throw new ResourceNotAvailableException("Project " + projectId + " must be REVISION, APROBADO or ATRASADO to have modules added");
        }

        PresentationSemester semester = project.getPresentationSemester();
        if (!presentationSemesterService.isModuleRegistrationOpen(semester)) {
            throw new ResourceNotAvailableException("Modules for " + semester.getSemester() + " can only be added before the "
                    + semester.getSemester() + " preevaluation date");
        }

        return scheduleNewModule(project, moduleDto.projectModuleId());
    }

    /**
     * ADMIN module registration: same as members but open until the day before the evaluation
     * date (past the preevaluation date) and for any project that isn't COMPLETADO/RECHAZADO, so
     * ATRASADO, CONDICIONADO and NP projects can still present this semester.
     */
    @Transactional
    public ProjectModuleDto addAdminProjectModule(int projectId, AddProjectModuleDto moduleDto) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " not found"));

        if (project.getStatus() == ProjectStatus.COMPLETADO || project.getStatus() == ProjectStatus.RECHAZADO) {
            throw new ResourceNotAvailableException("Project " + projectId + " is " + project.getStatus() + " and can't have modules added");
        }

        PresentationSemester semester = project.getPresentationSemester();
        if (!presentationSemesterService.isAdminModuleRegistrationOpen(semester)) {
            throw new ResourceNotAvailableException("Modules for " + semester.getSemester() + " can only be added before the "
                    + semester.getSemester() + " evaluation date");
        }

        return scheduleNewModule(project, moduleDto.projectModuleId());
    }

    /** Moves an NA module into the project's current semester as a new module (NA -> REVISION). */
    private ProjectModuleDto scheduleNewModule(Project project, int projectModuleId) {
        ProjectModule projectModule = project.getModules().stream()
                .filter(module -> module.getId() == projectModuleId)
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Module " + projectModuleId + " not found for project " + project.getId()));

        if (projectModule.getStatus() != ProjectModuleStatus.NA) {
            throw new ResourceNotAvailableException("Module " + projectModuleId + " is already part of project " + project.getId());
        }

        PresentationSemester semester = project.getPresentationSemester();
        projectModule.setStatus(ProjectModuleStatus.REVISION);
        projectModule.setCreatedSemester(semester);
        projectModule.setEvaluationSemester(semester);
        projectModuleRepository.save(projectModule);

        // The new module has to be preevaluated, so the project goes back to REVISION whatever
        // it was (APROBADO, ATRASADO, CONDICIONADO, NP); recomputeProjectStatusAfterPreevaluation
        // takes it from there once every REVISION module is preevaluated.
        changeStatus(project, ProjectStatus.REVISION);
        projectRepository.save(project);

        return ModuleMapper.projectModuleToProjectModuleDto(projectModule);
    }

    @Transactional
    public void removeProjectModule(int projectId, int projectModuleId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " not found"));

        ProjectModule projectModule = project.getModules().stream()
                .filter(module -> module.getId() == projectModuleId)
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Module " + projectModuleId + " not found for project " + projectId));

        if (projectModule.getModule().getId() == moduleService.getAspectosGeneralesModule().getId()) {
            throw new ResourceNotAvailableException("Module " + projectModuleId + " is required and can't be removed");
        }
        if (projectModule.getStatus() == ProjectModuleStatus.APROBADO) {
            throw new ResourceNotAvailableException("Module " + projectModuleId + " is APROBADO and can't be removed");
        }
        if (projectModule.getStatus() == ProjectModuleStatus.NA) {
            throw new ResourceNotAvailableException("Module " + projectModuleId + " is NA and isn't part of the project");
        }

        unscheduleModule(project, projectModule);
    }

    /**
     * Project members can only take back a module they added this semester, while it's still
     * REVISION and within the same window (and project statuses) as adding one. Modules carried
     * over from previous semesters and NP modules are left to an ADMIN.
     */
    @Transactional
    public void removeMemberProjectModule(int projectId, int projectModuleId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " not found"));

        boolean canRemoveModules = project.getStatus() == ProjectStatus.REVISION
                || project.getStatus() == ProjectStatus.APROBADO
                || project.getStatus() == ProjectStatus.ATRASADO;
        if (!canRemoveModules) {
            throw new ResourceNotAvailableException("Project " + projectId + " must be REVISION, APROBADO or ATRASADO to have modules removed");
        }

        PresentationSemester semester = project.getPresentationSemester();
        if (!presentationSemesterService.isModuleRegistrationOpen(semester)) {
            throw new ResourceNotAvailableException("Modules for " + semester.getSemester() + " can only be removed before the "
                    + semester.getSemester() + " preevaluation date");
        }

        ProjectModule projectModule = project.getModules().stream()
                .filter(module -> module.getId() == projectModuleId)
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Module " + projectModuleId + " not found for project " + projectId));

        if (projectModule.getModule().getId() == moduleService.getAspectosGeneralesModule().getId()) {
            throw new ResourceNotAvailableException("Module " + projectModuleId + " is required and can't be removed");
        }
        boolean addedThisSemester = projectModule.getCreatedSemester() != null
                && projectModule.getCreatedSemester().getId() == semester.getId();
        if (projectModule.getStatus() != ProjectModuleStatus.REVISION || !addedThisSemester) {
            throw new ResourceNotAvailableException("Only REVISION modules added this semester can be removed by project members");
        }

        unscheduleModule(project, projectModule);
    }

    /** Sends a module back to the pool (-> NA) and updates the project status. */
    private void unscheduleModule(Project project, ProjectModule projectModule) {
        projectModule.setStatus(ProjectModuleStatus.NA);
        projectModule.setCreatedSemester(null);
        projectModule.setEvaluationSemester(null);
        projectModuleRepository.save(projectModule);

        updateStatusAfterModuleRemoval(project);
    }

    /**
     * ADMIN-only: deletes a RECHAZADO project, see deleteProjectAndFiles.
     */
    @Transactional
    public void deleteProject(int projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " not found"));

        if (project.getStatus() != ProjectStatus.RECHAZADO) {
            throw new ResourceNotAvailableException("Only RECHAZADO projects can be deleted");
        }

        deleteProjectAndFiles(project);
    }

    /**
     * The project's advisor or one of its members leaves it; COMPLETADO projects can't be left.
     * <p>
     * When the advisor leaves, the project loses its advisor and becomes RECHAZADO. When the last
     * member leaves, the project is deleted (same as deleteProject). Either way the account is
     * kept, and a member is free to join or create another project.
     */
    @Transactional
    public void leaveProject(int projectId, String accountId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " not found"));

        if (project.getStatus() == ProjectStatus.COMPLETADO) {
            throw new ResourceNotAvailableException("COMPLETADO projects can't be left");
        }

        if (project.getAdvisor() != null && project.getAdvisor().getId().equals(accountId)) {
            // Before unlinking the advisor, so they're notified too
            changeStatus(project, ProjectStatus.RECHAZADO);
            project.setAdvisor(null);
            projectRepository.save(project);
            return;
        }

        ProjectMember membership = project.getMembers().stream()
                .filter(member -> member.getMember().getId().equals(accountId))
                .findFirst()
                .orElseThrow(() -> new AccessDeniedException("Account " + accountId + " isn't part of project " + projectId));

        // The loaded account still points at the membership; without unlinking it the flush fails
        // with a TransientPropertyValueException
        membership.getMember().setProjectMembership(null);
        project.getMembers().removeIf(member -> member.getId() == membership.getId());
        projectMemberRepository.delete(membership);

        if (project.getMembers().isEmpty()) {
            deleteProjectAndFiles(project);
        }
    }

    /**
     * The FK cascades take the project's members, evaluators, files (and reviews), modules (and
     * preevaluations/evaluations) and preevaluation comments with it; no account is deleted. Its
     * S3 directory is removed once the deletion is committed, so a rollback never leaves rows
     * pointing at missing objects.
     */
    private void deleteProjectAndFiles(Project project) {
        int projectId = project.getId();
        projectRepository.delete(project);

        // Every upload of the project (files and images) lives under this prefix; the shared
        // default cover is outside it
        String projectDirectory = "projects/" + projectId + "/";
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                s3Service.deleteObjectsWithPrefix(projectDirectory);
            }
        });
    }

    /**
     * ADMIN-only: deletes a module from the catalog. COMPLETADO projects are final, so they keep
     * the module with its preevaluations, evaluations and score. Every other project loses it
     * (and its preevaluations/evaluations, through the FK cascade), whatever its status, which
     * can leave some ATRASADO.
     * <p>
     * If the module was never preevaluated or evaluated in any project, it's deleted for real
     * along with its questions. Otherwise it's retired (deleted_at), since COMPLETADO projects or
     * their history may still point at it.
     */
    @Transactional
    public void deleteModule(int moduleId) {
        Module module = moduleRepository.findByIdAndDeletedAtIsNull(moduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Module " + moduleId + " not found"));

        if (module.getId() == moduleService.getAspectosGeneralesModule().getId()) {
            throw new ResourceNotAvailableException("Module " + moduleId + " is required on every project and can't be deleted");
        }

        List<ProjectModule> projectModules = projectModuleRepository.findByModuleId(moduleId);
        boolean wasPreevaluatedOrEvaluated = projectModulePreevaluationRepository.existsByProjectModule_Module_Id(moduleId)
                || projectModuleEvaluationRepository.existsByProjectModule_Module_Id(moduleId)
                || projectModules.stream().anyMatch(projectModule -> projectModule.getScore() != null);

        List<ProjectModule> removedProjectModules = projectModules.stream()
                .filter(projectModule -> !wasPreevaluatedOrEvaluated
                        || projectModule.getProject().getStatus() != ProjectStatus.COMPLETADO)
                .collect(Collectors.toList());

        // Keyed by id: Project's Lombok hashCode walks its modules, which point back at it
        Map<Integer, Project> affectedProjects = new HashMap<>();
        removedProjectModules.forEach(projectModule -> {
            Project project = projectModule.getProject();
            project.getModules().removeIf(existing -> existing.getId() == projectModule.getId());
            affectedProjects.put(project.getId(), project);
        });
        projectModuleRepository.deleteAll(removedProjectModules);

        if (wasPreevaluatedOrEvaluated) {
            module.setDeletedAt(LocalDateTime.now());
            moduleRepository.save(module);
        }
        else {
            // Includes retired questions, which Module.questions leaves out
            moduleQuestionRepository.deleteAll(moduleQuestionRepository.findByModuleId(moduleId));
            moduleRepository.delete(module);
        }

        for (Project project : affectedProjects.values()) {
            if (project.getStatus() == ProjectStatus.COMPLETADO) continue;
            updateStatusAfterModuleRemoval(project);
            recalculateProjectScore(project);
        }
    }

    /**
     * ADMIN-only: deletes a question from a module. COMPLETADO projects are final, so they keep
     * their evaluations of it and their scores. Every other project loses its evaluations of the
     * question, and the affected module and project scores are recalculated from what's left.
     * <p>
     * If no evaluation of the question is left, it's deleted for real. Otherwise it's retired
     * (deleted_at), so it's no longer shown or required but COMPLETADO evaluations keep it.
     */
    @Transactional
    public void deleteModuleQuestion(int moduleId, int questionId) {
        Module module = moduleRepository.findByIdAndDeletedAtIsNull(moduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Module " + moduleId + " not found"));
        ModuleQuestion moduleQuestion = module.getQuestions().stream()
                .filter(existing -> existing.getId() == questionId)
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Question " + questionId + " not found for module " + moduleId));

        // Evaluations need at least one question per module
        if (module.getQuestions().size() <= 1) {
            throw new ResourceNotAvailableException("Question " + questionId + " is the last question of module " + moduleId);
        }

        List<ProjectModuleEvaluation> evaluations = projectModuleEvaluationRepository.findByModuleQuestionId(questionId);
        List<ProjectModuleEvaluation> removedEvaluations = evaluations.stream()
                .filter(evaluation -> evaluation.getProjectModule().getProject().getStatus() != ProjectStatus.COMPLETADO)
                .collect(Collectors.toList());

        // Keyed by id: the entities' Lombok hashCode walks back and forth between them
        Map<Integer, ProjectModule> affectedProjectModules = new HashMap<>();
        removedEvaluations.forEach(evaluation ->
                affectedProjectModules.put(evaluation.getProjectModule().getId(), evaluation.getProjectModule()));
        projectModuleEvaluationRepository.deleteAll(removedEvaluations);

        module.getQuestions().removeIf(existing -> existing.getId() == questionId);
        if (removedEvaluations.size() < evaluations.size()) {
            moduleQuestion.setDeletedAt(LocalDateTime.now());
            moduleQuestionRepository.save(moduleQuestion);
        }
        else {
            moduleQuestionRepository.delete(moduleQuestion);
        }

        // Same average addProjectEvaluation uses, over the evaluations that are left
        Map<Integer, Project> affectedProjects = new HashMap<>();
        for (ProjectModule projectModule : affectedProjectModules.values()) {
            List<ProjectModuleEvaluation> remainingEvaluations = projectModuleEvaluationRepository.findByProjectModuleId(projectModule.getId());
            projectModule.setScore(remainingEvaluations.isEmpty()
                    ? null
                    : BigDecimal.valueOf(remainingEvaluations.stream()
                            .mapToInt(ProjectModuleEvaluation::getScore)
                            .average()
                            .orElse(0))
                            .setScale(2, RoundingMode.HALF_UP));
            projectModuleRepository.save(projectModule);
            affectedProjects.put(projectModule.getProject().getId(), projectModule.getProject());
        }

        affectedProjects.values().forEach(this::recalculateProjectScore);
    }

    private void updateStatusAfterModuleRemoval(Project project) {
        // Removing the only new module of the semester would otherwise let the project be
        // approved without presenting anything new, so it falls behind instead.
        boolean canFallBehind = project.getStatus() != ProjectStatus.COMPLETADO && project.getStatus() != ProjectStatus.RECHAZADO;
        if (canFallBehind && isMissingNewModule(project)) {
            changeStatus(project, ProjectStatus.ATRASADO);
            projectRepository.save(project);
            return;
        }

        recomputeProjectStatusAfterPreevaluation(project);
    }

    /**
     * The project score is the average of its scored APROBADO modules, so it's recalculated
     * after a module is removed or a module score changes. If what's left is every module approved and evaluated, the
     * project is now COMPLETADO, the same rule addProjectEvaluation applies.
     */
    private void recalculateProjectScore(Project project) {
        List<ProjectModule> scoredModules = project.getModules().stream()
                .filter(module -> module.getStatus() == ProjectModuleStatus.APROBADO && module.getScore() != null)
                .collect(Collectors.toList());

        if (scoredModules.isEmpty()) {
            project.setScore(null);
        }
        else {
            BigDecimal averageModuleScore = scoredModules.stream()
                    .map(ProjectModule::getScore)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(scoredModules.size()), 10, RoundingMode.HALF_UP);
            project.setScore(toProjectScore(averageModuleScore));
        }

        boolean everyModuleApprovedAndEvaluated = !project.getModules().isEmpty() && project.getModules().stream()
                .allMatch(module -> module.getStatus() == ProjectModuleStatus.APROBADO && module.getScore() != null);
        if (everyModuleApprovedAndEvaluated && project.getStatus() != ProjectStatus.RECHAZADO) {
            changeStatus(project, ProjectStatus.COMPLETADO);
        }

        projectRepository.save(project);
    }

    /**
     * Run daily. Every project still presenting in a semester whose rollover date (evaluation
     * date + 30 days) has passed moves on to the next semester: back to REVISION, and every
     * module presented so far is preevaluated again there (APROBADO -> REVISION, NP stays NP
     * until an ADMIN acts on it). COMPLETADO is final and RECHAZADO is an ADMIN decision, so
     * neither rolls over. A project several semesters behind catches up one semester at a time.
     */
    @Transactional
    public void rolloverProjects() {
        for (Project project : projectRepository.findByStatusNotIn(List.of(ProjectStatus.COMPLETADO, ProjectStatus.RECHAZADO))) {
            while (PresentationSemesterService.hasRolledOver(project.getPresentationSemester())) {
                PresentationSemester nextSemester = presentationSemesterService
                        .findOrCreateBySemester(PresentationSemesterService.getNextSemester(project.getPresentationSemester().getSemester()));

                project.setPresentationSemester(nextSemester);
                changeStatus(project, ProjectStatus.REVISION);

                List<ProjectModule> presentedModules = project.getModules().stream()
                        .filter(module -> module.getStatus() != ProjectModuleStatus.NA)
                        .collect(Collectors.toList());
                presentedModules.forEach(module -> {
                    if (module.getStatus() == ProjectModuleStatus.APROBADO) {
                        module.setStatus(ProjectModuleStatus.REVISION);
                    }
                    module.setEvaluationSemester(nextSemester);
                });
                projectModuleRepository.saveAll(presentedModules);
            }
            projectRepository.save(project);
        }
    }

    /**
     * Run daily, after the rollover. On a semester's preevaluation date, every project presenting
     * in it that hasn't added a new module (Aspectos Generales doesn't count) while it still has
     * NA modules to add becomes ATRASADO. Only on the date itself, so an ADMIN approving an
     * ATRASADO project afterwards isn't overridden the next day.
     */
    @Transactional
    public void markLateProjects() {
        LocalDate today = LocalDate.now();

        for (Project project : projectRepository.findByStatusNotIn(List.of(ProjectStatus.COMPLETADO, ProjectStatus.RECHAZADO, ProjectStatus.ATRASADO))) {
            if (!today.equals(project.getPresentationSemester().getPreevaluationDate())) continue;

            if (isMissingNewModule(project)) {
                changeStatus(project, ProjectStatus.ATRASADO);
                projectRepository.save(project);
            }
        }
    }

    /**
     * Whether the project hasn't added a new module this semester (Aspectos Generales doesn't
     * count) while it still has NA modules it could add.
     */
    private boolean isMissingNewModule(Project project) {
        int semesterId = project.getPresentationSemester().getId();
        int aspectosGeneralesId = moduleService.getAspectosGeneralesModule().getId();

        boolean hasNewModule = project.getModules().stream()
                .anyMatch(module -> module.getModule().getId() != aspectosGeneralesId
                        && module.getCreatedSemester() != null
                        && module.getCreatedSemester().getId() == semesterId);
        boolean hasModulesLeft = project.getModules().stream()
                .anyMatch(module -> module.getStatus() == ProjectModuleStatus.NA);

        return !hasNewModule && hasModulesLeft;
    }

    @Transactional
    public ProjectMembersDto addProjectMember(int projectId, AddProjectMemberDto accountDto) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " not found"));

        Account newMember = accountRepository.findById(accountDto.memberId())
                .orElseThrow(() -> new ResourceNotFoundException("Account" + accountDto.memberId() + " not found"));

        if (!newMember.getRole().equals("ALUMNO")) throw  new AccountNotEligibleException("Only Account with role ALUMNO can be added as project members");

        if (newMember.getProjectMembership() != null) throw new ResourceNotAvailableException("Account " + accountDto.memberId() + " is part of another project");

        if (project.getMembers().size() >= 3) throw new ResourceNotAvailableException("Project " + projectId + " can't have more members");

        ProjectMember newMembership = new ProjectMember();
        newMembership.setMember(newMember);
        newMembership.setProject(project);
        projectMemberRepository.save(newMembership);

        List<ProjectMember> projectMembers = project.getMembers();
        projectMembers.add(newMembership);
        project.setMembers(projectMembers);
        projectRepository.save(project);

        notificationService.notifyAccounts(projectMembersAndAdvisor(project), "Nuevo miembro",
                fullName(newMember) + " se unió al proyecto \"" + project.getName() + "\".");

        return ProjectMapper.projectToProjectMembersDto(project);
    }

    @Transactional
    public List<AccountDto> addProjectEvaluators(int projectId, AddProjectEvaluatorsDto evaluatorsDto) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " not found"));

        List<String> evaluatorIds = evaluatorsDto.evaluatorIds();
        if (new HashSet<>(evaluatorIds).size() != evaluatorIds.size()) {
            throw new BadRequestException("Evaluators can't be repeated in the request");
        }

        List<ProjectEvaluator> newEvaluators = new ArrayList<>();
        for (String evaluatorId : evaluatorIds) {
            Account evaluator = accountRepository.findById(evaluatorId)
                    .orElseThrow(() -> new ResourceNotFoundException("Account " + evaluatorId + " not found"));

            if (!evaluator.getRole().equals("EVALUADOR")) {
                throw new AccountNotEligibleException("Only Account with role EVALUADOR can be added as project evaluators");
            }

            if (projectEvaluatorRepository.existsByEvaluatorIdAndProjectId(evaluatorId, projectId)) {
                throw new ResourceNotAvailableException("Account " + evaluatorId + " is already an evaluator of project " + projectId);
            }

            ProjectEvaluator newEvaluator = new ProjectEvaluator();
            newEvaluator.setEvaluator(evaluator);
            newEvaluator.setProject(project);
            newEvaluators.add(newEvaluator);
        }

        projectEvaluatorRepository.saveAll(newEvaluators);
        project.getEvaluators().addAll(newEvaluators);

        return AccountMapper.projectEvaluatorsToAccountDto(project.getEvaluators());
    }

    public FileDto getFileDetails(int projectId, int fileId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " not found"));

        ProjectFile projectFile = projectFileRepository.findById(fileId)
                .orElseThrow(() -> new ResourceNotFoundException("File " + fileId + " not found"));

        return FilesMapper.fileToFileDto(projectFile);
    }

    public List<FileReviewDto> getFileReviews(int projectId, int fileId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " not found"));

        ProjectFile projectFile = projectFileRepository.findById(fileId)
                .orElseThrow(() -> new ResourceNotFoundException("File " + fileId + " not found"));

        return FileReviewMapper.fileReviewsToFileReviewsDto(projectFile.getReviews());
    }

    @Transactional
    public URL generateUploadUrl(int projectId, UploadFileDto file) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " not found"));

        ProjectFile projectFile = projectFileRepository.findById(file.id())
                .orElseThrow(() -> new ResourceNotFoundException("File " + file.id() + " not found"));

        if (!projectFileService.fileBelongsToProject(projectId, projectFile)) {
            throw new UnauthorizedException("User doesn't have permission to access this file");
        }

        if (!fileTypeService.isValidMimeType(projectFile.getFileType(), file)) {
            throw new ConflictException("The File Mime Type is incorrect");
        }

        if (projectFile.getStatus().equals(ProjectFileStatus.APROBADO)) {
            throw new ResourceNotAvailableException("Approved files can't be modified");
        }

        String previousKey = projectFile.getUrl();

        // Each upload gets its own unique key so CloudFront never serves a stale cached object
        // at a reused path once a file is replaced.
        String uniqueSuffix = UUID.randomUUID().toString();
        String fileKey;
        if (fileTypeService.isImageMimeType(file.mimeType())) {
            // Files stored on /images are Publicly Accessible
            fileKey = "projects/" + project.getId() + "/images/" + projectFile.getId() + "-" + uniqueSuffix;
        }
        else {
            // Files stored on /project/{id}/{fileId} are not Publicly Accessible
            fileKey = "projects/" + project.getId() + "/" + projectFile.getId() + "-" + uniqueSuffix;
        }
        projectFile.setUrl(fileKey);
        projectFile.setStatus(ProjectFileStatus.CARGANDO);
        projectFileRepository.save(projectFile);

        // Clean up the object this upload replaces, if there was a real one (not the empty
        // placeholder, and not the shared default cover image every project starts with).
        if (previousKey != null && !previousKey.isBlank() && !previousKey.equals("default_project.jpg")) {
            s3Service.deleteObject(previousKey);
        }

        return s3Service.createPresignedUrl(fileKey, file.mimeType(), file.size());
    }

    public URL getFileSignedUrl(int projectId, int fileId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " not found"));

        ProjectFile projectFile = projectFileRepository.findById(fileId)
                .orElseThrow(() -> new ResourceNotFoundException("File " + fileId + " not found"));

        if (!projectFileService.fileBelongsToProject(projectId, projectFile)) {
            throw new UnauthorizedException("User doesn't have permission to access this file");
        }

        if (!projectFileService.isProjectFileAccessible(projectFile)) {
            throw new ResourceNotAvailableException("The requested file is can't be accessed");
        }

        return cloudFrontService.createFileUrl(projectFile.getUrl());
    }

    public ProjectFileStatus getProjectFileStatus(int projectId, int fileId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " not found"));

        ProjectFile projectFile = projectFileRepository.findById(fileId)
                .orElseThrow(() -> new ResourceNotFoundException("File " + fileId + " not found"));

        if (!projectFileService.fileBelongsToProject(projectId, projectFile)) {
            throw new UnauthorizedException("User doesn't have permission to access this file");
        }

        return projectFile.getStatus();
    }

    public ProjectModulesDto getProjectModules(int id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + id + " not found"));

        return ProjectMapper.projectToProjectModulesDto(project);
    }

    public List<ProjectModulePreevaluationsDto> getProjectModulesPreevaluations(int projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " not found"));

        List<ProjectModule> modules = project.getModules();

        return ModuleMapper.projectModulesToProjectModulesPreevaluationsDto(modules);
    }

    @Transactional
    public void addModulePreevaluations(int projectId, List<AddPreevaluationDto> preevaluations, String evaluatorId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " not found"));

        ensureCanBePreevaluated(project);

        Account evaluator = accountRepository.findById(evaluatorId)
                .orElseThrow(() -> new ResourceNotFoundException("Account " + evaluatorId + " not found"));

        Map<Integer, ProjectModule> projectModuleById = project.getModules().stream()
                .collect(Collectors.toMap(ProjectModule::getId, module -> module));

        List<Integer> requiredModuleIds = project.getModules().stream()
                .filter(module -> module.getStatus() == ProjectModuleStatus.REVISION)
                .map(ProjectModule::getId)
                .collect(Collectors.toList());
        Set<Integer> submittedModuleIds = preevaluations.stream()
                .map(AddPreevaluationDto::projectModuleId)
                .collect(Collectors.toSet());
        if (!submittedModuleIds.containsAll(requiredModuleIds)) {
            throw new BadRequestException("All modules of project " + projectId + " must be preevaluated");
        }

        for (AddPreevaluationDto preevaluationDto : preevaluations) {
            ProjectModule projectModule = projectModuleById.get(preevaluationDto.projectModuleId());
            if (projectModule == null) {
                throw new ResourceNotFoundException("Module " + preevaluationDto.projectModuleId() + " not found for project " + projectId);
            }
            // NA modules aren't part of the project; preevaluating one would approve a module
            // the team never added. NP modules can be preevaluated again once the team fixes them.
            if (projectModule.getStatus() == ProjectModuleStatus.NA) {
                throw new BadRequestException("Module " + preevaluationDto.projectModuleId() + " isn't part of project " + projectId + " and can't be preevaluated");
            }

            ProjectModulePreevaluation preevaluation = projectModulePreevaluationRepository
                    .findByProjectModuleIdAndEvaluatorId(projectModule.getId(), evaluatorId)
                    .orElseGet(ProjectModulePreevaluation::new);
            preevaluation.setStatus(preevaluationDto.status());
            preevaluation.setProgress(preevaluationDto.progress());
            preevaluation.setEvaluator(evaluator);
            preevaluation.setProjectModule(projectModule);
            preevaluation.setPresentationSemester(projectModule.getEvaluationSemester());
            projectModulePreevaluationRepository.save(preevaluation);

            // PRESENTE means the team showed adequate progress on this module - it's now ready
            // for full evaluation. NP means the evaluators didn't consider it ready, so the
            // module is dropped from this semester.
            projectModule.setStatus(preevaluationDto.status() == ModulePreevaluationStatus.NP
                    ? ProjectModuleStatus.NP
                    : ProjectModuleStatus.APROBADO);
            projectModuleRepository.save(projectModule);
        }

        recomputeProjectStatusAfterPreevaluation(project);
    }

    private void recomputeProjectStatusAfterPreevaluation(Project project) {
        // RECHAZADO is an ADMIN decision, nothing but an ADMIN changes it.
        if (project.getStatus() == ProjectStatus.RECHAZADO) {
            return;
        }

        List<ProjectModule> evaluableModules = project.getModules().stream()
                .filter(module -> module.getStatus() != ProjectModuleStatus.NA)
                .collect(Collectors.toList());

        boolean stillPending = evaluableModules.stream()
                .anyMatch(module -> module.getStatus() == ProjectModuleStatus.REVISION);
        if (stillPending) {
            return;
        }

        boolean anyNotPresent = evaluableModules.stream()
                .anyMatch(module -> module.getStatus() == ProjectModuleStatus.NP);

        // COMPLETADO additionally requires every module to have been evaluated, which only
        // happens in addProjectEvaluation - preevaluation alone can only get a project to
        // APROBADO.
        changeStatus(project, anyNotPresent ? ProjectStatus.CONDICIONADO : ProjectStatus.APROBADO);
        projectRepository.save(project);
    }

    @Transactional
    public void markProjectAbsentFromPreevaluation(int projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " not found"));

        ensureCanBePreevaluated(project);

        // Nothing was presented, so every module of the project (NA ones aren't part of it) is NP
        List<ProjectModule> presentedModules = project.getModules().stream()
                .filter(module -> module.getStatus() != ProjectModuleStatus.NA)
                .collect(Collectors.toList());
        presentedModules.forEach(module -> module.setStatus(ProjectModuleStatus.NP));
        projectModuleRepository.saveAll(presentedModules);

        changeStatus(project, ProjectStatus.NP);
        projectRepository.save(project);
    }

    private void ensureCanBePreevaluated(Project project) {
        // COMPLETADO is final: a preevaluation (or absence) would send it back to APROBADO/NP
        if (project.getStatus() == ProjectStatus.COMPLETADO) {
            throw new ResourceNotAvailableException("Project " + project.getId() + " is COMPLETADO and can't be preevaluated");
        }
        if (project.getStatus() == ProjectStatus.RECHAZADO) {
            throw new ResourceNotAvailableException("Project " + project.getId() + " is RECHAZADO and can't be preevaluated");
        }
        if (project.getStatus() == ProjectStatus.ATRASADO) {
            throw new ResourceNotAvailableException("Project " + project.getId() + " is ATRASADO, it has to add a new module before being preevaluated");
        }

        PresentationSemester semester = project.getPresentationSemester();
        if (enforcePreevaluationDate && !presentationSemesterService.isPreevaluationOpen(semester)) {
            throw new ResourceNotAvailableException("Project " + project.getId() + " can only be preevaluated between the "
                    + PresentationSemesterService.getPreviousSemester(semester.getSemester()) + " rollover and the day before the "
                    + semester.getSemester() + " evaluation date");
        }
    }

    public List<PreevaluationCommentDto> getPreevaluationComments(int projectId) {
        if (!projectRepository.existsById(projectId)) {
            throw new ResourceNotFoundException("Project " + projectId + " not found");
        }

        List<PreevaluationComment> comments = preevaluationCommentRepository.findByProjectIdOrderByCreatedAtDesc(projectId);
        return PreevaluationCommentMapper.preevaluationCommentsToDto(comments);
    }

    @Transactional
    public PreevaluationCommentDto addPreevaluationComment(int projectId, CreatePreevaluationCommentDto commentDto, String accountId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " not found"));

        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account " + accountId + " not found"));

        PreevaluationComment comment = new PreevaluationComment();
        comment.setComment(commentDto.comment());
        comment.setAccount(account);
        comment.setProject(project);
        comment.setPresentationSemester(project.getPresentationSemester());
        preevaluationCommentRepository.save(comment);

        return PreevaluationCommentMapper.preevaluationCommentToDto(comment);
    }

    public ProjectEvaluationsDto getProjectEvaluations(int projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " not found"));

        List<ProjectModuleScoreDto> moduleScores = ModuleMapper.projectModulesToProjectModuleScoresDto(projectId, project.getModules());

        List<String> evaluatorIds = project.getEvaluators().stream()
                .map(evaluator -> evaluator.getEvaluator().getId())
                .collect(Collectors.toList());

        return ProjectMapper.projectToProjectEvaluationsDto(project, moduleScores, evaluatorIds);
    }

    public List<ProjectModuleQuestionsDto> getProjectModuleQuestions(int projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " not found"));

        // Only modules that passed preevaluation (APROBADO) are ready for full evaluation;
        // matches addProjectEvaluation's requirement.
        List<ProjectModule> evaluableModules = project.getModules().stream()
                .filter(projectModule -> projectModule.getStatus() == ProjectModuleStatus.APROBADO)
                .collect(Collectors.toList());

        return ModuleMapper.projectModulesToProjectModuleQuestionsDto(evaluableModules);
    }

    public ProjectModuleEvaluationsDto getProjectModuleEvaluations(int projectId, int projectModuleId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " not found"));

        ProjectModule projectModule = project.getModules().stream()
                .filter(module -> module.getId() == projectModuleId)
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Module " + projectModuleId + " not found for project " + projectId));

        List<ProjectModuleEvaluation> evaluations = projectModuleEvaluationRepository.findByProjectModuleId(projectModuleId);

        return ModuleMapper.projectModuleToProjectModuleEvaluationsDto(projectId, projectModule, evaluations);
    }

    @Transactional
    public void addProjectEvaluation(int projectId, List<CreateModuleEvaluationDto> evaluations, String evaluatorId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " not found"));

        boolean isEvaluable = project.getStatus() == ProjectStatus.APROBADO
                || project.getStatus() == ProjectStatus.COMPLETADO;
        if (!isEvaluable) {
            throw new ResourceNotAvailableException("Project " + projectId + " must be APROBADO to be evaluated");
        }

        // ATRASADO projects are already rejected above, they aren't APROBADO.
        if (enforceEvaluationDate) {
            LocalDate evaluationDate = project.getPresentationSemester().getEvaluationDate();
            if (evaluationDate == null || !evaluationDate.equals(LocalDate.now())) {
                throw new ResourceNotAvailableException("Project " + projectId + " can only be evaluated on its evaluation date");
            }
        }

        Account evaluator = accountRepository.findById(evaluatorId)
                .orElseThrow(() -> new ResourceNotFoundException("Account " + evaluatorId + " not found"));

        // Only modules that passed preevaluation (APROBADO) are required and counted in the
        // score; NA modules aren't being presented, and NP modules were dropped this semester.
        List<ProjectModule> evaluableModules = project.getModules().stream()
                .filter(projectModule -> projectModule.getStatus() == ProjectModuleStatus.APROBADO)
                .collect(Collectors.toList());

        // Every (projectModuleId, moduleQuestionId) pair the project actually requires.
        Map<Integer, List<Integer>> requiredQuestionIdsByModule = evaluableModules.stream()
                .collect(Collectors.toMap(
                        ProjectModule::getId,
                        projectModule -> projectModule.getModule().getQuestions().stream()
                                .map(ModuleQuestion::getId)
                                .collect(Collectors.toList())
                ));

        // What was actually submitted, grouped the same way.
        Map<Integer, Map<Integer, Integer>> submittedScoresByModule = new HashMap<>();
        for (CreateModuleEvaluationDto evaluation : evaluations) {
            submittedScoresByModule
                    .computeIfAbsent(evaluation.projectModuleId(), key -> new HashMap<>())
                    .put(evaluation.moduleQuestionId(), evaluation.score());
        }

        if (!requiredQuestionIdsByModule.keySet().equals(submittedScoresByModule.keySet())) {
            throw new BadRequestException("All modules of project " + projectId + " must be evaluated");
        }
        for (Map.Entry<Integer, List<Integer>> requiredEntry : requiredQuestionIdsByModule.entrySet()) {
            Set<Integer> submittedQuestionIds = submittedScoresByModule.get(requiredEntry.getKey()).keySet();
            if (!submittedQuestionIds.equals(Set.copyOf(requiredEntry.getValue()))) {
                throw new BadRequestException("All questions of module " + requiredEntry.getKey() + " must be evaluated");
            }
        }

        // Lazy reset: the first evaluation submitted in a new semester wipes the previous
        // semester's evaluations and scores, so a project's score only ever covers the modules
        // and evaluators of a single semester. Deferred until now (rather than done when a
        // module is added) so adding and then removing a module doesn't destroy anything.
        int currentSemesterId = project.getPresentationSemester().getId();
        List<ProjectModuleEvaluation> existingEvaluations = projectModuleEvaluationRepository.findByProjectModule_Project_Id(projectId);
        boolean hasPreviousSemesterEvaluations = existingEvaluations.stream()
                .anyMatch(existing -> existing.getPresentationSemester() == null
                        || existing.getPresentationSemester().getId() != currentSemesterId);
        if (hasPreviousSemesterEvaluations) {
            projectModuleEvaluationRepository.deleteAll(existingEvaluations);
            project.getModules().forEach(module -> module.setScore(null));
            projectModuleRepository.saveAll(project.getModules());
            project.setScore(null);
        }

        Map<Integer, ProjectModule> projectModuleById = evaluableModules.stream()
                .collect(Collectors.toMap(ProjectModule::getId, projectModule -> projectModule));

        // Re-submitting overwrites the evaluator's previous answers; each evaluator only ever
        // has one current score per module question.
        for (CreateModuleEvaluationDto evaluationDto : evaluations) {
            ProjectModule projectModule = projectModuleById.get(evaluationDto.projectModuleId());
            ModuleQuestion moduleQuestion = projectModule.getModule().getQuestions().stream()
                    .filter(question -> question.getId() == evaluationDto.moduleQuestionId())
                    .findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("Question " + evaluationDto.moduleQuestionId() + " not found"));

            ProjectModuleEvaluation projectModuleEvaluation = projectModuleEvaluationRepository
                    .findByEvaluatorIdAndProjectModuleIdAndModuleQuestionId(evaluatorId, projectModule.getId(), moduleQuestion.getId())
                    .orElseGet(ProjectModuleEvaluation::new);
            projectModuleEvaluation.setEvaluator(evaluator);
            projectModuleEvaluation.setProjectModule(projectModule);
            projectModuleEvaluation.setModuleQuestion(moduleQuestion);
            projectModuleEvaluation.setScore(evaluationDto.score());
            projectModuleEvaluation.setPresentationSemester(project.getPresentationSemester());
            projectModuleEvaluationRepository.save(projectModuleEvaluation);
        }

        for (ProjectModule projectModule : evaluableModules) {
            List<ProjectModuleEvaluation> moduleEvaluations = projectModuleEvaluationRepository.findByProjectModuleId(projectModule.getId());

            double averageScore = moduleEvaluations.stream()
                    .mapToInt(ProjectModuleEvaluation::getScore)
                    .average()
                    .orElse(0);
            projectModule.setScore(BigDecimal.valueOf(averageScore).setScale(2, RoundingMode.HALF_UP));
            projectModuleRepository.save(projectModule);
        }

        BigDecimal averageModuleScore = evaluableModules.stream()
                .map(ProjectModule::getScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(evaluableModules.size()), 10, RoundingMode.HALF_UP);

        // Rescale the 1-5 average onto a 0-100 scale (5/5 -> 100, 1/5 -> 20). No bonuses: not
        // for module count, and not for how many evaluators reviewed the project.
        BigDecimal projectScore = toProjectScore(averageModuleScore);

        project.setScore(projectScore);

        // COMPLETADO: every module the project ever selected is APROBADO and has now been
        // evaluated (every APROBADO module just got a score above, so it's enough to check
        // that none are left pending/NA/NP).
        boolean everyModuleApprovedAndEvaluated = project.getModules().stream()
                .allMatch(module -> module.getStatus() == ProjectModuleStatus.APROBADO && module.getScore() != null);
        boolean becameCompleted = everyModuleApprovedAndEvaluated && project.getStatus() != ProjectStatus.COMPLETADO;
        // Not changeStatus: becoming COMPLETADO is part of the evaluation notification below
        if (everyModuleApprovedAndEvaluated) {
            project.setStatus(ProjectStatus.COMPLETADO);
        }

        projectRepository.save(project);

        notificationService.notifyAccounts(projectMembers(project), "Proyecto evaluado",
                "El proyecto \"" + project.getName() + "\" fue evaluado. Calificación: " + projectScore + "."
                        + (becameCompleted ? " Ahora está COMPLETADO." : ""));
    }

    @Transactional
    public FileReviewDto createProjectFileReview(int projectId, int fileId, String accountId, CreateFileReviewDto fileReviewDto) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " not found"));

        ProjectFile file = projectFileRepository.findById(fileId)
                .orElseThrow(() -> new ResourceNotFoundException("File " + fileId + " not found"));

        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account " + accountId + " not found"));

        if (!projectFileService.fileBelongsToProject(projectId, file)) throw new ResourceNotFoundException("File " + fileId + " not found for project " + projectId);

        FileReview fileReview = new FileReview();
        fileReview.setStatus(fileReviewDto.status());
        fileReview.setReview(fileReviewDto.review());
        fileReview.setFile(file);
        fileReview.setAccount(account);
        fileReviewRepository.save(fileReview);

        if (projectFileService.isProjectFileAccessible(file)) {
            file.setStatus(ProjectFileStatus.valueOf(fileReviewDto.status().name()));
            projectFileRepository.save(file);
        }

        notificationService.notifyAccounts(projectMembers(project), "Archivo revisado",
                "El archivo \"" + file.getFileType().getName() + "\" del proyecto \"" + project.getName()
                        + "\" fue revisado: " + fileReviewDto.status() + ".");

        return FileReviewMapper.fileReviewToFileReviewDto(fileReview);
    }

    /** Rescales an average module score (1-5) onto the 0-100 project score. */
    public static BigDecimal toProjectScore(BigDecimal averageModuleScore) {
        return averageModuleScore
                .divide(MAX_MODULE_SCORE, 10, RoundingMode.HALF_UP)
                .multiply(SCORE_SCALE_FACTOR)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /** Sets the project status and, if it actually changed, notifies its members and advisor. */
    private void changeStatus(Project project, ProjectStatus newStatus) {
        ProjectStatus previousStatus = project.getStatus();
        project.setStatus(newStatus);
        if (previousStatus == newStatus) return;

        notificationService.notifyAccounts(projectMembersAndAdvisor(project), "Estatus del proyecto actualizado",
                "El proyecto \"" + project.getName() + "\" cambió de " + previousStatus + " a " + newStatus + ".");
    }

    private void notifyAdvisorAssigned(Project project, Account advisor) {
        notificationService.notifyAccounts(List.of(advisor), "Asignado como asesor",
                "Fuiste asignado como asesor del proyecto \"" + project.getName() + "\".");
    }

    private static List<Account> projectMembers(Project project) {
        if (project.getMembers() == null) return new ArrayList<>();
        return project.getMembers().stream()
                .map(ProjectMember::getMember)
                .collect(Collectors.toList());
    }

    private static List<Account> projectMembersAndAdvisor(Project project) {
        List<Account> accounts = projectMembers(project);
        if (project.getAdvisor() != null) accounts.add(project.getAdvisor());
        return accounts;
    }

    private static String fullName(Account account) {
        String lastname = account.getLastname() == null ? "" : " " + account.getLastname();
        return (account.getName() == null ? "" : account.getName()) + lastname;
    }

    public static boolean isPresentationSemesterValid(String presentationSemester) {
        LocalDate now = LocalDate.now();
        int currentYear = now.getYear();
        int nextYear = currentYear + 1;
        int month = now.getMonthValue();

        if (month >= 1 && month <=4) {
            if (presentationSemester.equals(currentYear + "A") || presentationSemester.equals(currentYear + "B")) {
                return true;
            }
        }
        else if (month >= 5 && month <= 10) {
            if (presentationSemester.equals(currentYear + "B") || presentationSemester.equals(nextYear + "A")) {
                return true;
            }
        }
        else if (month >= 11 && month <= 12) {
            if (presentationSemester.equals(nextYear  + "A") || presentationSemester.equals(nextYear  + "B")) {
                return true;
            }
        }
        return false;
    }
}
