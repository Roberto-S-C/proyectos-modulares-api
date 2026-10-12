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
        long conditioned = countFor(statusCounts, ProjectStatus.CONDICIONADO);
        long notPresent = countFor(statusCounts, ProjectStatus.NP);
        long completed = countFor(statusCounts, ProjectStatus.COMPLETADO);
        long late = countFor(statusCounts, ProjectStatus.ATRASADO);

        return new EvaluationDashboardDto(
                presentationSemester,
                revision + approved + rejected + conditioned + notPresent + completed + late,
                revision,
                approved,
                rejected,
                conditioned,
                notPresent,
                completed,
                late
        );
    }

    private static long countFor(List<ProjectStatusCount> statusCounts, ProjectStatus status) {
        return statusCounts.stream()
                .filter(statusCount -> statusCount.getStatus() == status)
                .mapToLong(ProjectStatusCount::getTotal)
                .sum();
    }
}
