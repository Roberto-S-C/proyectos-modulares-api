package mx.udg.cucei.proyectosmodulares.mapper;

import mx.udg.cucei.proyectosmodulares.dto.*;
import mx.udg.cucei.proyectosmodulares.model.Project;
import mx.udg.cucei.proyectosmodulares.model.ProjectEvaluator;

import java.util.List;
import java.util.stream.Collectors;

public class ProjectMapper {
    public static ProjectDto projectToProjectDto(Project project) {
        List<ImageDto> projectImagesDto = ImagesMapper.projectImagesToImagesDto(project.getImages());

        return new ProjectDto(
                project.getId(),
                project.getName(),
                project.getStatus(),
                project.getPresentation_date(),
                projectImagesDto
        );
    }

    public static List<ProjectDto> projectEvaluationsToProjectsDto(List<ProjectEvaluator> projectEvaluations) {
       return projectEvaluations.stream()
               .map(project -> ProjectMapper.projectToProjectDto(project.getProject()))
               .collect(Collectors.toList());
    }

    public static ProjectDescriptionDto projectToProjectDescriptionDto(Project project) {
        List<ImageDto> projectImagesDto = ImagesMapper.projectImagesToImagesDto(project.getImages());

        return new ProjectDescriptionDto(
                project.getId(),
                project.getName(),
                project.getDescription(),
                projectImagesDto
        );
    }

    public static ProjectFilesDto projectToProjectFilesDto(Project project) {
        List<ImageDto> projectImagesDto = ImagesMapper.projectImagesToImagesDto(project.getImages());
        List<FileDto> projectFilesDto = FilesMapper.filesToFilesDto(project.getFiles());

        return new ProjectFilesDto(
                project.getId(),
                project.getName(),
                projectFilesDto,
                projectImagesDto
        );
    }

    public static ProjectMembersDto projectToProjectMembersDto(Project project) {
        List<ImageDto> projectImagesDto = ImagesMapper.projectImagesToImagesDto(project.getImages());
        AccountDto advisor = AccountMapper.accountToAccountDto(project.getAdvisor());
        List<AccountDto> members = AccountMapper.projectMembersToAccountDto(project.getMembers());


        return new ProjectMembersDto(
                project.getId(),
                project.getName(),
                advisor,
                members,
                projectImagesDto
        );
    }

    public static ProjectCommentsDto projectToProjectCommentsDto(Project project) {
        List<ImageDto> images = ImagesMapper.projectImagesToImagesDto(project.getImages());
        List<CommentDto> comments = CommentMapper.commentsToCommentsDto(project.getComments());

        return new ProjectCommentsDto(
                project.getId(),
                project.getName(),
                images,
                comments
        );
    }

    public static ProjectModulesDto projectToProjectModulesDto(Project project) {
        List<ImageDto> images = ImagesMapper.projectImagesToImagesDto(project.getImages());
        List<ProjectModuleDto> modules = project.getModules().stream().map(projectModule -> ModuleMapper.projectModuleToProjectModuleDto(projectModule)).toList();

        return new ProjectModulesDto(
                project.getId(),
                project.getName(),
                modules,
                images
        );

    }
}
