package mx.udg.cucei.proyectosmodulares.mapper;

import mx.udg.cucei.proyectosmodulares.dto.EvaluationDashboardDto;
import mx.udg.cucei.proyectosmodulares.enums.ProjectStatus;
import mx.udg.cucei.proyectosmodulares.repository.ProjectStatusCount;

import java.util.List;

public class EvaluationMapper {
    public static EvaluationDashboardDto statusCountsToEvaluationDashboardDto(String presentationSemester, List<ProjectStatusCount> statusCounts) {
        long revision = countFor(statusCounts, ProjectStatus.REVISION);
        long approved = countFor(statusCounts, ProjectStatus.APROVADO);
        long rejected = countFor(statusCounts, ProjectStatus.RECHAZADO);

        return new EvaluationDashboardDto(
                presentationSemester,
                revision + approved + rejected,
                revision,
                approved,
                rejected
        );
    }

    private static long countFor(List<ProjectStatusCount> statusCounts, ProjectStatus status) {
        return statusCounts.stream()
                .filter(statusCount -> statusCount.getStatus() == status)
                .mapToLong(ProjectStatusCount::getTotal)
                .sum();
    }
}
