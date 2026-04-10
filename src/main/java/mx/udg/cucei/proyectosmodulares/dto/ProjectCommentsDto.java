package mx.udg.cucei.proyectosmodulares.dto;

import java.util.List;

public record ProjectCommentsDto(
        int id,
        String name,
        List<ImageDto> images,
        List<CommentDto> comments
) {}

