package mx.udg.cucei.proyectosmodulares.mapper;

import mx.udg.cucei.proyectosmodulares.dto.*;
import mx.udg.cucei.proyectosmodulares.enums.ProjectStatus;
import mx.udg.cucei.proyectosmodulares.model.Account;
import mx.udg.cucei.proyectosmodulares.model.PresentationSemester;
import mx.udg.cucei.proyectosmodulares.model.Project;
import mx.udg.cucei.proyectosmodulares.model.ProjectEvaluator;
import mx.udg.cucei.proyectosmodulares.model.ProjectFile;

import java.util.List;
import java.util.stream.Collectors;

public class ProjectMapper {
    private static String getCoverImageUrl(Project project) {
        return project.getFiles()
                .stream()
                .filter(file -> "Portada".equals(file.getFileType().getName()))
                .findFirst()
                .map(ProjectFile::getUrl)
                .orElse("");
    }

    public static ProjectDto projectToProjectDto(Project project) {
        return new ProjectDto(
                project.getId(),
                project.getName(),
                project.getStatus(),
                project.getDescription(),
                project.getPresentationSemester().getEvaluationDate(),
                project.getPresentationSemester().getPreevaluationDate(),
                project.getPresentationSemester().getSemester(),
                getCoverImageUrl(project)
        );
    }

    public static List<ProjectDto> projectEvaluationsToProjectsDto(List<ProjectEvaluator> projectEvaluations) {
       return projectEvaluations.stream()
               .map(project -> ProjectMapper.projectToProjectDto(project.getProject()))
               .collect(Collectors.toList());
    }

    public static ProjectFilesDto projectToProjectFilesDto(Project project) {
        List<FileDto> projectFilesDto = FilesMapper.filesToFilesDto(project.getFiles());

        return new ProjectFilesDto(
                project.getId(),
                project.getName(),
                projectFilesDto
        );
    }

    public static ProjectMembersDto projectToProjectMembersDto(Project project) {
        // null once the advisor left the project
        AccountDto advisor = project.getAdvisor() == null ? null : AccountMapper.accountToAccountDto(project.getAdvisor());
        List<AccountDto> members = AccountMapper.projectMembersToAccountDto(project.getMembers());


        return new ProjectMembersDto(
                project.getId(),
                project.getName(),
                advisor,
                members,
                getCoverImageUrl(project)
        );
    }

    public static ProjectModulesDto projectToProjectModulesDto(Project project) {
        List<ProjectModuleDto> modules = project.getModules().stream().map(projectModule -> ModuleMapper.projectModuleToProjectModuleDto(projectModule)).toList();

        return new ProjectModulesDto(
                project.getId(),
                project.getName(),
                modules,
                project.getStatus(),
                getCoverImageUrl(project)
        );

    }

    public static ProjectEvaluationsDto projectToProjectEvaluationsDto(Project project, List<ProjectModuleScoreDto> moduleScores, List<String> evaluatorIds) {
        return new ProjectEvaluationsDto(
                project.getName(),
                getCoverImageUrl(project),
                project.getScore(),
                moduleScores,
                evaluatorIds
        );
    }

    public static Project createProjectDtoToProject(CreateProjectDto projectDto, Account advisor, PresentationSemester presentationSemester) {
        Project project = new Project();
        project.setName(projectDto.name());
        project.setDescription(projectDto.description());
        project.setStatus(ProjectStatus.REVISION);
        project.setPresentationSemester(presentationSemester);
        project.setAdvisor(advisor);
        return project;
    }
}
