package mx.udg.cucei.proyectosmodulares.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProjectModuleSemesterDto(
        @NotBlank
        @Size(max = 5)
        String presentationSemester
) {}
