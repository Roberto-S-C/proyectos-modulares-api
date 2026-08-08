package mx.udg.cucei.proyectosmodulares.dto;

import mx.udg.cucei.proyectosmodulares.enums.ProjectFileStatus;
import mx.udg.cucei.proyectosmodulares.model.FileType;

public record FileDto(
    int id,
    String link,
    ProjectFileStatus status,
    FileType fileType
) {}

