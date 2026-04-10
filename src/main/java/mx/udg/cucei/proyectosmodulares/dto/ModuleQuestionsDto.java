package mx.udg.cucei.proyectosmodulares.dto;

import java.util.List;

public record ModuleQuestionsDto(
    int id,
    String name,
    List<ModuleQuestionDto> questions
) {}
