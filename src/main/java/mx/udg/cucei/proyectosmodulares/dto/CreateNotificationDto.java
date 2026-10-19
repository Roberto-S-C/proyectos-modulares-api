package mx.udg.cucei.proyectosmodulares.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

// Every account with one of the roles receives it, plus the accounts in receiverIds
public record CreateNotificationDto(
        @NotBlank
        @Size(max = 100)
        String title,
        @NotBlank
        @Size(max = 500)
        String content,
        List<@NotNull @Pattern(regexp = "ALUMNO|EVALUADOR|USUARIO", message = "Role must be ALUMNO, EVALUADOR or USUARIO") String> roles,
        List<@NotBlank String> receiverIds
) {}
