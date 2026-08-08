package mx.udg.cucei.proyectosmodulares.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddProjectMemberDto(
        @NotBlank
        @Size(max = 36)
        String memberId
) {}

