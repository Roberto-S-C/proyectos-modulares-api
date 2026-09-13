package mx.udg.cucei.proyectosmodulares.mapper;

import mx.udg.cucei.proyectosmodulares.dto.*;
import mx.udg.cucei.proyectosmodulares.model.Module;
import mx.udg.cucei.proyectosmodulares.model.ProjectModule;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class ModuleMapper {
    public static ModuleDto moduleToModuleDto(Module module) {
        return new ModuleDto(module.getId(), module.getName());
    }

    public static ProjectModuleDto projectModuleToProjectModuleDto(ProjectModule projectModule) {
        return new ProjectModuleDto(projectModule.getId(), projectModule.getModule().getName(), projectModule.getStatus());
    }

    public static ProjectModulePreevaluationsDto projectModuleToProjectModulePreevaluationsDto(ProjectModule module) {
        List<PreevaluationDto> preevaluations = module.getPreevaluations().stream()
                .map(preevaluation -> new PreevaluationDto(
                        preevaluation.getId(),
                        preevaluation.getProgress().getLabel(),
                        preevaluation.getStatus(),
                        AccountMapper.accountToAccountDto(preevaluation.getEvaluator())
                )).collect(Collectors.toList());
        return new ProjectModulePreevaluationsDto(
                ModuleMapper.projectModuleToProjectModuleDto(module),
                preevaluations
        );
    }

    public static List<ProjectModulePreevaluationsDto> projectModulesToProjectModulesPreevaluationsDto(List<ProjectModule> modules) {
        return modules.stream().map(module ->
                ModuleMapper.projectModuleToProjectModulePreevaluationsDto(module)
        ).collect(Collectors.toList());
    }

    public static ModuleQuestionsDto moduleToModuleQuestionsDto(Module module) {
        List<ModuleQuestionDto> questions = new ArrayList<>();
        module.getQuestions().forEach(question -> questions.add(new ModuleQuestionDto(question.getId(), question.getQuestion())));
        return new ModuleQuestionsDto(module.getId(), module.getName(), questions);
    }
}
