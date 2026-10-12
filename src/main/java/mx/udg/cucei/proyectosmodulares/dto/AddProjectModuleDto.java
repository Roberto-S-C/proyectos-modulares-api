package mx.udg.cucei.proyectosmodulares.dto;

import jakarta.validation.constraints.Positive;

public record AddProjectModuleDto(
        @Positive
        int projectModuleId
) {}
