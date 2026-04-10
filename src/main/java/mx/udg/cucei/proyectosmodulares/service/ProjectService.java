package mx.udg.cucei.proyectosmodulares.service;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.*;
import mx.udg.cucei.proyectosmodulares.exception.ResourceNotFoundException;
import mx.udg.cucei.proyectosmodulares.mapper.ProjectMapper;
import mx.udg.cucei.proyectosmodulares.model.Project;
import mx.udg.cucei.proyectosmodulares.repository.ProjectRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProjectService {
    private final ProjectRepository projectRepository;

    public List<ProjectDto> getAllProjects() {
        List<ProjectDto> projects = new ArrayList<ProjectDto>();
        projectRepository.findAll().forEach(project -> {
            projects.add(ProjectMapper.projectToProjectDto(project));
        });
        return projects;
    }

    public ProjectDto getProject(int id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + id + " Not Found"));

        return ProjectMapper.projectToProjectDto(project);
    }

    public ProjectDescriptionDto getProjectDescription(int id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + id + " Not Found"));

        return ProjectMapper.projectToProjectDescriptionDto(project);
    }

    public ProjectFilesDto getProjectFiles(int id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + id + " Not Found"));

        return ProjectMapper.projectToProjectFilesDto(project);
    }

    public ProjectMembersDto getProjectMembers(int id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + id + " Not Found"));

        return ProjectMapper.projectToProjectMembersDto(project);
    }

    public ProjectCommentsDto getProjectComments(int id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + id + " Not Found"));

        return ProjectMapper.projectToProjectCommentsDto(project);
    }

    public ProjectModulesDto getProjectModules(int id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + id + " Not Found"));

        return ProjectMapper.projectToProjectModulesDto(project);
    }
}