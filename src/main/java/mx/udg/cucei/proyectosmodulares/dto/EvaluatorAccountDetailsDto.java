package mx.udg.cucei.proyectosmodulares.dto;

import java.util.List;

public record EvaluatorAccountDetailsDto(
        String id,
        String name,
        String lastname,
        String email,
        String role,
        String profilePicture,
        List<ProjectDto> advisedProjects,
        List<ProjectDto> evaluatedProjects
) implements AccountDetailsDto{}

