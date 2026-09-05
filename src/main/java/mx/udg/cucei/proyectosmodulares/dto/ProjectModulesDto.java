package mx.udg.cucei.proyectosmodulares.dto;

import mx.udg.cucei.proyectosmodulares.enums.ProjectStatus;

import java.util.List;

public record ProjectModulesDto(
        int id,
        String name,
        List<ProjectModuleDto> modules,
        ProjectStatus projectStatus,
        String coverImageUrl
) {}

