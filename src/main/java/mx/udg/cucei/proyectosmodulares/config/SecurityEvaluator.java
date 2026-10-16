package mx.udg.cucei.proyectosmodulares.config;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.exception.ResourceNotFoundException;
import mx.udg.cucei.proyectosmodulares.model.Project;
import mx.udg.cucei.proyectosmodulares.model.ProjectMember;
import mx.udg.cucei.proyectosmodulares.repository.ProjectEvaluatorRepository;
import mx.udg.cucei.proyectosmodulares.repository.ProjectMemberRepository;
import mx.udg.cucei.proyectosmodulares.repository.ProjectRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component("securityEvaluator")
@RequiredArgsConstructor
public class SecurityEvaluator {
    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectRepository projectRepository;
    private final ProjectEvaluatorRepository projectEvaluatorRepository;

    public boolean isProjectMember(String userId, int projectId) {
        Optional<ProjectMember> membership = projectMemberRepository.findByMemberId(userId);
        return membership.isPresent() && membership.get().getProject().getId() == projectId;
    }

    public boolean isProjectAdvisor(String userId, int projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project " + projectId + " doesn't exist"));
        // A project's advisor is removed when they leave it
        return project.getAdvisor() != null && project.getAdvisor().getId().equals(userId);
    }

    public boolean isProjectEvaluator(String userId, int projectId) {
        return projectEvaluatorRepository.existsByEvaluatorIdAndProjectId(userId, projectId);
    }
}
