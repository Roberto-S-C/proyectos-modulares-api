package mx.udg.cucei.proyectosmodulares.dto;

import java.time.Instant;

public record PreevaluationCommentDto(
        int id,
        String comment,
        Instant createdAt,
        String username,
        String presentationSemester
) {}
