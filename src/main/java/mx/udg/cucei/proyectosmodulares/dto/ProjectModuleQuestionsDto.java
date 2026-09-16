package mx.udg.cucei.proyectosmodulares.dto;

import java.util.List;

public record ProjectModuleQuestionsDto(
        int projectModuleId,
        String moduleName,
        List<ModuleQuestionDto> questions
) {}
