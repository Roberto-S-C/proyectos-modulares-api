package mx.udg.cucei.proyectosmodulares.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateModuleDto(
        @NotBlank
        @Size(max = 100)
        String name,

        @NotEmpty
        List<@NotBlank @Size(max = 250) String> questions
) {}
