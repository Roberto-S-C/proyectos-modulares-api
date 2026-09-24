package mx.udg.cucei.proyectosmodulares.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record AddProjectEvaluatorsDto(
        @NotEmpty
        List<@NotBlank @Size(max = 36) String> evaluatorIds
) {}
