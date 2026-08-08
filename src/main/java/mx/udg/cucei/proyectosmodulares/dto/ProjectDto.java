package mx.udg.cucei.proyectosmodulares.dto;

import mx.udg.cucei.proyectosmodulares.enums.ProjectStatus;

public record ProjectDto(
        int id,
        String name,
        ProjectStatus status,
        String description,
        String presentationDate,
        String coverImageUrl
) {}

