package mx.udg.cucei.proyectosmodulares.dto;

import mx.udg.cucei.proyectosmodulares.enums.ProjectStatus;

import java.time.LocalDate;

public record ProjectDto(
        int id,
        String name,
        ProjectStatus status,
        String description,
        LocalDate presentationDate,
        String presentationSemester,
        String coverImageUrl
) {}

