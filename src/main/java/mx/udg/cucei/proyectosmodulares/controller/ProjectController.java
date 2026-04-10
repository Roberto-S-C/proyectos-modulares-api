package mx.udg.cucei.proyectosmodulares.controller;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.*;
import mx.udg.cucei.proyectosmodulares.service.ProjectService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/projects")
@RequiredArgsConstructor
public class ProjectController {
    private final ProjectService projectService;

    @GetMapping
    public List<ProjectDto> getProjects() {
        return projectService.getAllProjects();
    }

    @GetMapping("/{id}")
    public ProjectDto getProject(@PathVariable int id) {
        return projectService.getProject(id);
    }

    @GetMapping("/{id}/description")
    public ProjectDescriptionDto getProjectDescription(@PathVariable int id) {
        return projectService.getProjectDescription(id);
    }

//    @GetMapping("/{id}/evaluation")
//    public List<ProjectFileDto> getProjectFiles(@PathVariable int id) {
//
//    }

    @GetMapping("/{id}/files")
    public ProjectFilesDto getProjectFiles(@PathVariable int id) {
        return projectService.getProjectFiles(id);
    }

    @GetMapping("/{id}/members")
    public ProjectMembersDto getProjectMembers(@PathVariable int id) {
        return projectService.getProjectMembers(id);
    }

    @GetMapping("/{id}/modules")
    public ProjectModulesDto getProjectModules(@PathVariable int id) {
        return projectService.getProjectModules(id);
    }

    @GetMapping("/{id}/comments")
    public ProjectCommentsDto getProjectComments(@PathVariable int id) {
        return projectService.getProjectComments(id);
    }

}
