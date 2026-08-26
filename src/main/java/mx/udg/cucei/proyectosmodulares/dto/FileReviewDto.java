package mx.udg.cucei.proyectosmodulares.dto;

import mx.udg.cucei.proyectosmodulares.enums.FileReviewStatus;

import java.time.Instant;

public record FileReviewDto(
    int id,
    String review,
    FileReviewStatus status,
    Instant createdAt,
    String username
) {}

