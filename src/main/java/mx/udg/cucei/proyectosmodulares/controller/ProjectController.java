package mx.udg.cucei.proyectosmodulares.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.*;
import mx.udg.cucei.proyectosmodulares.enums.ProjectFileStatus;
import mx.udg.cucei.proyectosmodulares.service.ProjectService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URL;
import java.util.List;

@RestController
@RequestMapping("/projects")
@RequiredArgsConstructor
public class ProjectController {
    private final ProjectService projectService;

    @GetMapping
    public PageDto<ProjectDto> getProjects(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String semester,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "asc") String sort) {
        return projectService.searchProjects(name, semester, status, !"desc".equalsIgnoreCase(sort), page, size);
    }

    // Every project at once, for pickers that filter on the device
    @GetMapping("/all")
    public List<ProjectDto> getAllProjects() {
        return projectService.getAllProjects();
    }

    @GetMapping("/{id}")
    public ProjectDto getProject(@PathVariable int id) {
        return projectService.getProject(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ALUMNO')")
    public ProjectDto createProject(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateProjectDto projectDto) {
        return projectService.createProject(projectDto, jwt.getSubject());
    }
    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @securityEvaluator.isProjectMember(#jwt.subject, #id) or @securityEvaluator.isProjectAdvisor(#jwt.subject, #id)")
    public ProjectDto updateProject(@AuthenticationPrincipal Jwt jwt, @PathVariable int id, @Valid @RequestBody UpdateProjectDto project) {
        return projectService.updateProject(project, id);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteProject(@PathVariable int id) {
        projectService.deleteProject(id);
    }

    // The caller leaves the project, whether they're its advisor or one of its members
    @DeleteMapping("/{id}/members/me")
    @PreAuthorize("@securityEvaluator.isProjectMember(#jwt.subject, #id) or @securityEvaluator.isProjectAdvisor(#jwt.subject, #id)")
    public void leaveProject(@AuthenticationPrincipal Jwt jwt, @PathVariable int id) {
        projectService.leaveProject(id, jwt.getSubject());
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ProjectDto updateProjectStatus(@PathVariable int id, @Valid @RequestBody UpdateProjectStatusDto statusDto) {
        return projectService.updateProjectStatus(id, statusDto);
    }

    @GetMapping("/{id}/members")
    public ProjectMembersDto getProjectMembers(@PathVariable int id) {
        return projectService.getProjectMembers(id);
    }

    @GetMapping("/{id}/evaluators")
    @PreAuthorize("hasRole('ADMIN')")
    public List<AccountDto> getProjectEvaluators(@PathVariable int id) {
        return projectService.getProjectEvaluators(id);
    }

    @PostMapping("/{id}/evaluators")
    @PreAuthorize("hasRole('ADMIN')")
    public List<AccountDto> addProjectEvaluators(@PathVariable int id, @Valid @RequestBody AddProjectEvaluatorsDto evaluators) {
        return projectService.addProjectEvaluators(id, evaluators);
    }

    @PostMapping("/{id}/members")
    @PreAuthorize("@securityEvaluator.isProjectMember(#jwt.subject, #id)")
    public ProjectMembersDto addProjectMember(@AuthenticationPrincipal Jwt jwt, @PathVariable int id, @Valid @RequestBody AddProjectMemberDto member) {
        return projectService.addProjectMember(id, member);
    }

    @GetMapping("/{id}/modules")
    public ProjectModulesDto getProjectModules(@PathVariable int id) {
        return projectService.getProjectModules(id);
    }

    @PostMapping("/{id}/modules")
    @PreAuthorize("@securityEvaluator.isProjectMember(#jwt.subject, #id)")
    public ProjectModuleDto addProjectModule(@AuthenticationPrincipal Jwt jwt, @PathVariable int id, @Valid @RequestBody AddProjectModuleDto moduleDto) {
        return projectService.addProjectModule(id, moduleDto);
    }

    @PostMapping("/{id}/modules/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ProjectModuleDto addAdminProjectModule(@PathVariable int id, @Valid @RequestBody AddProjectModuleDto moduleDto) {
        return projectService.addAdminProjectModule(id, moduleDto);
    }

    @DeleteMapping("/{id}/modules/{projectModuleId}")
    @PreAuthorize("hasRole('ADMIN') or @securityEvaluator.isProjectMember(#jwt.subject, #id)")
    public void removeProjectModule(@AuthenticationPrincipal Jwt jwt, @PathVariable int id, @PathVariable int projectModuleId) {
        if ("ADMIN".equals(jwt.getClaimAsString("role"))) {
            projectService.removeProjectModule(id, projectModuleId);
        }
        else {
            projectService.removeMemberProjectModule(id, projectModuleId);
        }
    }

    @GetMapping("/{id}/modules/preevaluations")
    @PreAuthorize("hasRole('ADMIN') or @securityEvaluator.isProjectAdvisor(#jwt.subject, #id) or @securityEvaluator.isProjectMember(#jwt.subject, #id) or hasRole('EVALUADOR')")
    public List<ProjectModulePreevaluationsDto> getProjectModulesPreevaluations(@AuthenticationPrincipal Jwt jwt, @PathVariable int id) {
        return projectService.getProjectModulesPreevaluations(id);
    }

    @PostMapping("/{id}/modules/preevaluations")
    @PreAuthorize("hasRole('ADMIN') or hasRole('EVALUADOR')")
    public void addProjectModulePreevaluations(@AuthenticationPrincipal Jwt jwt, @PathVariable int id, @Valid @RequestBody List<AddPreevaluationDto> preevaluations) {
        projectService.addModulePreevaluations(id, preevaluations, jwt.getSubject());
    }

    @PostMapping("/{id}/modules/preevaluations/absence")
    @PreAuthorize("hasRole('ADMIN') or hasRole('EVALUADOR')")
    public void markProjectAbsentFromPreevaluation(@AuthenticationPrincipal Jwt jwt, @PathVariable int id) {
        projectService.markProjectAbsentFromPreevaluation(id);
    }

    @GetMapping("/{id}/preevaluation-comments")
    @PreAuthorize("hasRole('ADMIN') or hasRole('EVALUADOR') or @securityEvaluator.isProjectAdvisor(#jwt.subject, #id)")
    public List<PreevaluationCommentDto> getPreevaluationComments(@AuthenticationPrincipal Jwt jwt, @PathVariable int id) {
        return projectService.getPreevaluationComments(id);
    }

    @PostMapping("/{id}/preevaluation-comments")
    @PreAuthorize("hasRole('ADMIN') or hasRole('EVALUADOR') or @securityEvaluator.isProjectAdvisor(#jwt.subject, #id)")
    public PreevaluationCommentDto addPreevaluationComment(@AuthenticationPrincipal Jwt jwt, @PathVariable int id, @Valid @RequestBody CreatePreevaluationCommentDto commentDto) {
        return projectService.addPreevaluationComment(id, commentDto, jwt.getSubject());
    }

    @GetMapping("/{id}/evaluations")
    @PreAuthorize("hasRole('ADMIN') or hasRole('EVALUADOR') or @securityEvaluator.isProjectAdvisor(#jwt.subject, #id) or @securityEvaluator.isProjectMember(#jwt.subject, #id)")
    public ProjectEvaluationsDto getProjectEvaluations(@AuthenticationPrincipal Jwt jwt, @PathVariable int id) {
        return projectService.getProjectEvaluations(id);
    }

    @PostMapping("/{id}/evaluations")
    @PreAuthorize("hasRole('ADMIN') or hasRole('EVALUADOR')")
    public void addProjectEvaluation(@AuthenticationPrincipal Jwt jwt, @PathVariable int id, @Valid @RequestBody List<CreateModuleEvaluationDto> evaluations) {
        projectService.addProjectEvaluation(id, evaluations, jwt.getSubject());
    }

    @GetMapping("/{id}/modules/questions")
    @PreAuthorize("hasRole('ADMIN') or hasRole('EVALUADOR')")
    public List<ProjectModuleQuestionsDto> getProjectModuleQuestions(@AuthenticationPrincipal Jwt jwt, @PathVariable int id) {
        return projectService.getProjectModuleQuestions(id);
    }

    @GetMapping("/{id}/modules/{projectModuleId}/evaluations")
    @PreAuthorize("hasRole('ADMIN') or hasRole('EVALUADOR')")
    public ProjectModuleEvaluationsDto getProjectModuleEvaluations(@AuthenticationPrincipal Jwt jwt, @PathVariable int id, @PathVariable int projectModuleId) {
        return projectService.getProjectModuleEvaluations(id, projectModuleId);
    }

    @GetMapping("/{id}/files")
    @PreAuthorize("hasRole('ADMIN') or @securityEvaluator.isProjectMember(#jwt.subject, #id) or @securityEvaluator.isProjectAdvisor(#jwt.subject, #id)")
    public ProjectFilesDto getProjectFiles(@AuthenticationPrincipal Jwt jwt, @PathVariable int id) {
        return projectService.getProjectFiles(id);
    }

    @GetMapping("/{id}/files/{fileId}")
    @PreAuthorize("hasRole('ADMIN') or @securityEvaluator.isProjectMember(#jwt.subject, #id) or @securityEvaluator.isProjectAdvisor(#jwt.subject, #id)")
    public FileDto getFileDetails(@AuthenticationPrincipal Jwt jwt, @PathVariable int id, @PathVariable int fileId) {
        return projectService.getFileDetails(id, fileId);
    }

    @PostMapping("/{id}/files/upload-url")
    @PreAuthorize("@securityEvaluator.isProjectMember(#jwt.subject, #id)")
    public URL generateUploadUrl(@AuthenticationPrincipal Jwt jwt, @PathVariable int id, @Valid @RequestBody UploadFileDto file) {
        return projectService.generateUploadUrl(id, file);
    }

    @GetMapping("/{id}/files/{fileId}/signed-url")
    @PreAuthorize("hasRole('ADMIN') or @securityEvaluator.isProjectMember(#jwt.subject, #id) or @securityEvaluator.isProjectAdvisor(#jwt.subject, #id)")
    public URL getFileSignedUrl(@AuthenticationPrincipal Jwt jwt, @PathVariable int id, @PathVariable int fileId) {
        return projectService.getFileSignedUrl(id, fileId);
    }

    @GetMapping("/{id}/files/{fileId}/status")
    @PreAuthorize("hasRole('ADMIN') or @securityEvaluator.isProjectAdvisor(#jwt.subject, #id) or @securityEvaluator.isProjectMember(#jwt.subject, #id)")
    public ProjectFileStatus getProjectFileStatus(@AuthenticationPrincipal Jwt jwt, @PathVariable int id, @PathVariable int fileId) {
        return projectService.getProjectFileStatus(id, fileId);
    }

    @GetMapping("/{id}/files/{fileId}/reviews")
    @PreAuthorize("hasRole('ADMIN') or @securityEvaluator.isProjectMember(#jwt.subject, #id) or @securityEvaluator.isProjectAdvisor(#jwt.subject, #id)")
    public List<FileReviewDto> getProjectFileReviews(@AuthenticationPrincipal Jwt jwt, @PathVariable int id, @PathVariable int fileId) {
        return projectService.getFileReviews(id, fileId);
    }

    @PostMapping("/{id}/files/{fileId}/reviews")
    @PreAuthorize("hasRole('ADMIN') or @securityEvaluator.isProjectAdvisor(#jwt.subject, #id)")
    public FileReviewDto addProjectFileReview(@AuthenticationPrincipal Jwt jwt, @PathVariable int id, @PathVariable int fileId, @Valid @RequestBody CreateFileReviewDto fileReviewDto) {
        return projectService.createProjectFileReview(id, fileId, jwt.getSubject(), fileReviewDto);
    }
}
