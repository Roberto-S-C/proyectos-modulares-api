package mx.udg.cucei.proyectosmodulares.dto;

import java.util.List;

public record ProjectDto(
        int id,
        String name,
        String status,
        String presentation_date,
        List<ImageDto> images
) {}

