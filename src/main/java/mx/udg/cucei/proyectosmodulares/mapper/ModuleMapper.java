package mx.udg.cucei.proyectosmodulares.mapper;

import mx.udg.cucei.proyectosmodulares.dto.ModuleDto;
import mx.udg.cucei.proyectosmodulares.dto.ModuleQuestionDto;
import mx.udg.cucei.proyectosmodulares.dto.ModuleQuestionsDto;
import mx.udg.cucei.proyectosmodulares.dto.ProjectModuleDto;
import mx.udg.cucei.proyectosmodulares.model.Module;
import mx.udg.cucei.proyectosmodulares.model.ProjectModule;

import java.util.ArrayList;
import java.util.List;

public class ModuleMapper {
    public static ModuleDto moduleToModuleDto(Module module) {
        return new ModuleDto(module.getId(), module.getName());
    }

    public static ProjectModuleDto projectModuleToProjectModuleDto(ProjectModule projectModule) {
        return new ProjectModuleDto(projectModule.getId(), projectModule.getModule().getName(), projectModule.getStatus());
    }

    public static ModuleQuestionsDto moduleToModuleQuestionsDto(Module module) {
        List<ModuleQuestionDto> questions = new ArrayList<>();
        module.getQuestions().forEach(question -> questions.add(new ModuleQuestionDto(question.getId(), question.getQuestion())));
        return new ModuleQuestionsDto(module.getId(), module.getName(), questions);
    }
}
