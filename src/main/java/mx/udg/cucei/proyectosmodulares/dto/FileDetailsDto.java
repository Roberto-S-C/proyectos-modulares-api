package mx.udg.cucei.proyectosmodulares.dto;

import java.util.List;

public record FileDetailsDto (
    FileDto file,
    List<FileReviewDto> reviews
) {}

