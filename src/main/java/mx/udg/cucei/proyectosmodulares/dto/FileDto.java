package mx.udg.cucei.proyectosmodulares.dto;

import mx.udg.cucei.proyectosmodulares.model.FileType;

public record FileDto(
    int id,
    String link,
    String status,
    FileType fileType
) {}

