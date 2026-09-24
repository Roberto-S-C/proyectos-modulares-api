package mx.udg.cucei.proyectosmodulares.service;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.EvaluationDashboardDto;
import mx.udg.cucei.proyectosmodulares.mapper.EvaluationMapper;
import mx.udg.cucei.proyectosmodulares.repository.ProjectRepository;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EvaluationService {
    private final ProjectRepository projectRepository;

    public EvaluationDashboardDto getEvaluationDashboard(String presentationSemester) {
        return EvaluationMapper.statusCountsToEvaluationDashboardDto(
                presentationSemester,
                projectRepository.countByStatusForPresentationSemester(presentationSemester)
        );
    }
}
