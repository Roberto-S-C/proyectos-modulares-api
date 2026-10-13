package mx.udg.cucei.proyectosmodulares.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record UpdateAccountRoleDto(
        @NotNull
        @Pattern(regexp = "USUARIO|ALUMNO|EVALUADOR|ADMIN", message = "Role must be USUARIO, ALUMNO, EVALUADOR or ADMIN")
        String role
) {}
