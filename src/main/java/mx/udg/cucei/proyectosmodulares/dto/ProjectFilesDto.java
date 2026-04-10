package mx.udg.cucei.proyectosmodulares.dto;


import java.util.List;

public record ProjectFilesDto(
        int id,
        String name,
        List<FileDto> files,
        List<ImageDto> images
) {}

