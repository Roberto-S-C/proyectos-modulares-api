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
import mx.udg.cucei.proyectosmodulares.mapper.ProjectMapper;
import mx.udg.cucei.proyectosmodulares.model.*;
import mx.udg.cucei.proyectosmodulares.model.Module;
import mx.udg.cucei.proyectosmodulares.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URL;
import java.time.LocalDate;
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
    // Project score = average module score + a small bonus per module (rewards breadth) + a small
    // bonus per distinct evaluator (rewards being reviewed by more people).
    private static final BigDecimal MODULE_COUNT_BONUS = new BigDecimal("0.10");
    private static final BigDecimal EVALUATOR_COUNT_BONUS = new BigDecimal("0.02");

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
    private final PresentationSemesterService presentationSemesterService;
    private final S3Service s3Service;
    private final CloudFrontService cloudFrontService;

    public List<ProjectDto> getAllProjects() {
        List<ProjectDto> projects = new ArrayList<ProjectDto>();
        projectRepository.findAll().forEach(project -> {
            projects.add(ProjectMapper.projectToProjectDto(project));
        });
        return projects;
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
        List<Module> allModules = new ArrayList<>();
        moduleRepository.findAll().forEach(allModules::add);

        List<ProjectModule> projectModules = allModules.stream().map(module -> {
            ProjectModule projectModule = new ProjectModule();
            projectModule.setProject(newProject);
            projectModule.setModule(module);
            projectModule.setStatus(selectedModuleIds.contains(module.getId()) ? ProjectModuleStatus.REVISION : ProjectModuleStatus.NA);
            return projectModule;
        }).collect(Collectors.toList());
        projectModuleRepository.saveAll(projectModules);

        return ProjectMapper.projectToProjectDto(
                projectRepository.findById(newProject.getId()).orElseThrow(() -> new ResourceNotFoundException("Unable to create project"))
        );
    }

    @Transactional
    public ProjectDto updateProject(UpdateProjectDto projectDto, int projectId, String userId, String userRole) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project" + projectId + " not found"));

        if (projectDto.getName() != null) project.setName(projectDto.getName());
        if (projectDto.getDescription() != null) project.setDescription(projectDto.getDescription());

        if (projectDto.getStatus() != null) {
            if (!userRole.equals("ADMIN")) throw new UnauthorizedException("Required ADMIN role for this action");
            project.setStatus(projectDto.getStatus());
        }

        if (projectDto.getPresentationSemester() != null) {
            if (!project.getStatus().equals("REVISION")) throw new ResourceNotAvailableException("Presentation Semester can't be modified for this project");
            if (!isPresentationSemesterValid(projectDto.getPresentationSemester())) throw new BadRequestException("Invalid Presentation Semester");

            if (projectDto.getAdvisorId() == null) throw new BadRequestException("Missing Advisor in the body of the request");
            Account advisor = accountRepository.findById(projectDto.getAdvisorId()).orElseThrow(() -> new ResourceNotFoundException("Account " + projectDto.getAdvisorId() + " doesn't exist"));
            if (!accountService.isAdvisor(advisor)) throw new AccountNotEligibleException("Account " + projectDto.getAdvisorId() + " can't be an Advisor");
            if (!accountService.isAdvisorAvailable(advisor)) throw new ResourceNotAvailableException("Account " + projectDto.getAdvisorId() + " is not available");

            PresentationSemester presentationSemester = presentationSemesterService.findOrCreateBySemester(projectDto.getPresentationSemester());
            project.setPresentationSemester(presentationSemester);
            project.setAdvisor(advisor);
        }

        projectRepository.save(project);
        return ProjectMapper.projectToProjectDto(project);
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

        if (projectFile.getStatus().equals(ProjectFileStatus.APROVADO)) {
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
    public void addModulePreevaluation(int projectId, AddPreevaluationDto preevaluationDto, String evaluatorId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " not found"));

        ProjectModule projectModule = project.getModules().stream()
                .filter(module -> module.getId() == preevaluationDto.projectModuleId())
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Module " + preevaluationDto.projectModuleId() + " not found for project " + projectId));

        Account evaluator = accountRepository.findById(evaluatorId)
                .orElseThrow(() -> new ResourceNotFoundException("Account " + evaluatorId + " not found"));

        ProjectModulePreevaluation preevaluation = projectModulePreevaluationRepository
                .findByProjectModuleIdAndEvaluatorId(projectModule.getId(), evaluatorId)
                .orElseGet(ProjectModulePreevaluation::new);
        preevaluation.setStatus(preevaluationDto.status());
        preevaluation.setProgress(preevaluationDto.progress());
        preevaluation.setEvaluator(evaluator);
        preevaluation.setProjectModule(projectModule);
        projectModulePreevaluationRepository.save(preevaluation);

        if (preevaluationDto.status() == ModulePreevaluationStatus.AUSENTE) {
            project.setStatus(ProjectStatus.RECHAZADO);
            projectRepository.save(project);

            projectModule.setStatus(ProjectModuleStatus.RECHAZADO);
            projectModuleRepository.save(projectModule);
        }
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

        return ModuleMapper.projectModulesToProjectModuleQuestionsDto(project.getModules());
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

        if (project.getStatus() != ProjectStatus.APROVADO) {
            throw new ResourceNotAvailableException("Project " + projectId + " must be APROVADO to be evaluated");
        }

//        LocalDate presentationDate = project.getPresentationSemester().getDate();
//        if (presentationDate == null || !presentationDate.equals(LocalDate.now())) {
//            throw new ResourceNotAvailableException("Project " + projectId + " can only be evaluated on its presentation date");
//        }

        Account evaluator = accountRepository.findById(evaluatorId)
                .orElseThrow(() -> new ResourceNotFoundException("Account " + evaluatorId + " not found"));

        if (projectModuleEvaluationRepository.existsByEvaluatorIdAndProjectModule_Project_Id(evaluatorId, projectId)) {
            throw new ResourceNotAvailableException("Account " + evaluatorId + " has already evaluated project " + projectId);
        }

        List<ProjectModule> projectModules = project.getModules();

        // Every (projectModuleId, moduleQuestionId) pair the project actually requires.
        Map<Integer, List<Integer>> requiredQuestionIdsByModule = projectModules.stream()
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

        Map<Integer, ProjectModule> projectModuleById = projectModules.stream()
                .collect(Collectors.toMap(ProjectModule::getId, projectModule -> projectModule));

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
            projectModuleEvaluationRepository.save(projectModuleEvaluation);
        }

        Set<String> distinctEvaluatorIds = new HashSet<>();
        for (ProjectModule projectModule : projectModules) {
            List<ProjectModuleEvaluation> moduleEvaluations = projectModuleEvaluationRepository.findByProjectModuleId(projectModule.getId());

            double averageScore = moduleEvaluations.stream()
                    .mapToInt(ProjectModuleEvaluation::getScore)
                    .average()
                    .orElse(0);
            projectModule.setScore(BigDecimal.valueOf(averageScore).setScale(2, RoundingMode.HALF_UP));
            projectModuleRepository.save(projectModule);

            moduleEvaluations.forEach(moduleEvaluation -> distinctEvaluatorIds.add(moduleEvaluation.getEvaluator().getId()));
        }

        BigDecimal averageModuleScore = projectModules.stream()
                .map(ProjectModule::getScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(projectModules.size()), 10, RoundingMode.HALF_UP);

        BigDecimal moduleCountBonus = MODULE_COUNT_BONUS.multiply(BigDecimal.valueOf(projectModules.size()));
        BigDecimal evaluatorCountBonus = EVALUATOR_COUNT_BONUS.multiply(BigDecimal.valueOf(distinctEvaluatorIds.size()));

        BigDecimal projectScore = averageModuleScore.add(moduleCountBonus).add(evaluatorCountBonus)
                .setScale(2, RoundingMode.HALF_UP);

        project.setScore(projectScore);
        projectRepository.save(project);
    }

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

        return FileReviewMapper.fileReviewToFileReviewDto(fileReview);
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
