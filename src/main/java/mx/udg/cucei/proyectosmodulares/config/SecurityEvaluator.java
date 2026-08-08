package mx.udg.cucei.proyectosmodulares.config;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.exception.UnauthorizedException;
import mx.udg.cucei.proyectosmodulares.model.ProjectMember;
import mx.udg.cucei.proyectosmodulares.repository.ProjectMemberRepository;
import org.springframework.stereotype.Component;

@Component("securityEvaluator")
@RequiredArgsConstructor
public class SecurityEvaluator {
    private final ProjectMemberRepository projectMemberRepository;

    public boolean isProjectMember(String userId, int projectId) {
        ProjectMember membership = projectMemberRepository.findByMemberId(userId)
                .orElseThrow(() -> new UnauthorizedException("User doesn't have permissions to access the project"));
        return membership.getProject().getId() == projectId;
    }
}
