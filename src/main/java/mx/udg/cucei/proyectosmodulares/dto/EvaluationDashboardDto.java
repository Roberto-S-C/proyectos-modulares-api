package mx.udg.cucei.proyectosmodulares.dto;

public record EvaluationDashboardDto(
        String presentationSemester,
        long totalProjects,
        long revisionProjects,
        long approvedProjects,
        long rejectedProjects,
        long conditionedProjects,
        long notPresentProjects,
        long completedProjects,
        long lateProjects
) {}
