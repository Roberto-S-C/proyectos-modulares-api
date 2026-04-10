package mx.udg.cucei.proyectosmodulares.dto;

import java.util.List;

public record ProjectDescriptionDto(
        int id,
        String name,
        String description,
        List<ImageDto> images
) {}

