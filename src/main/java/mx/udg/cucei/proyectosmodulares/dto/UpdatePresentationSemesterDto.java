package mx.udg.cucei.proyectosmodulares.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record UpdatePresentationSemesterDto(
        @NotNull
        LocalDate date
) {}
