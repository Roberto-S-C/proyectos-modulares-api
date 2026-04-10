package mx.udg.cucei.proyectosmodulares.dto;

import java.util.List;

public record ProjectModulesDto(
        int id,
        String name,
        List<ProjectModuleDto> modules,
        List<ImageDto> images
) {}

