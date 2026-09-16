package mx.udg.cucei.proyectosmodulares.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record CreateProjectDto(
        @NotBlank
        @Size(max = 100)
        String name,
        @NotBlank
        @Size(max = 500)
        String description,
        @NotBlank
        @Size(max = 5)
        String presentationSemester,
        @NotEmpty
        @Size(max = 10)
        Set<Integer> modules,
        @NotBlank
        @Size(max = 36)
        String advisorId
) {}

