package mx.udg.cucei.proyectosmodulares.dto;

import mx.udg.cucei.proyectosmodulares.enums.ProjectModuleStatus;

public record ProjectModuleDto(
        int id,
        String name,
        ProjectModuleStatus status,
        String presentationSemester,
        // The semester the module was added in (null while NA)
        String createdSemester
) {}


