package mx.udg.cucei.proyectosmodulares.dto;

import jakarta.validation.constraints.NotNull;
import mx.udg.cucei.proyectosmodulares.enums.ProjectStatus;

public record UpdateProjectStatusDto(
        @NotNull
        ProjectStatus status
) {}
