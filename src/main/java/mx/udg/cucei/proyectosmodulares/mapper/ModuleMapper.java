package mx.udg.cucei.proyectosmodulares.mapper;

import mx.udg.cucei.proyectosmodulares.dto.*;
import mx.udg.cucei.proyectosmodulares.model.Account;
import mx.udg.cucei.proyectosmodulares.model.Module;
import mx.udg.cucei.proyectosmodulares.model.ProjectModule;
import mx.udg.cucei.proyectosmodulares.model.ProjectModuleEvaluation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ModuleMapper {
    public static ModuleDto moduleToModuleDto(Module module) {
        return new ModuleDto(module.getId(), module.getName());
    }

    public static ProjectModuleDto projectModuleToProjectModuleDto(ProjectModule projectModule) {
        return new ProjectModuleDto(
                projectModule.getId(),
                projectModule.getModule().getName(),
                projectModule.getStatus(),
                projectModule.getEvaluationSemester() != null ? projectModule.getEvaluationSemester().getSemester() : null,
                projectModule.getCreatedSemester() != null ? projectModule.getCreatedSemester().getSemester() : null
        );
    }

    public static ProjectModulePreevaluationsDto projectModuleToProjectModulePreevaluationsDto(ProjectModule module) {
        List<PreevaluationDto> preevaluations = module.getPreevaluations().stream()
                .map(preevaluation -> new PreevaluationDto(
                        preevaluation.getId(),
                        preevaluation.getProgress() != null ? preevaluation.getProgress().getLabel() : null,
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

    public static ProjectModuleQuestionsDto projectModuleToProjectModuleQuestionsDto(ProjectModule projectModule) {
        List<ModuleQuestionDto> questions = projectModule.getModule().getQuestions().stream()
                .map(question -> new ModuleQuestionDto(question.getId(), question.getQuestion()))
                .collect(Collectors.toList());
        return new ProjectModuleQuestionsDto(
                projectModule.getId(),
                projectModule.getModule().getName(),
                questions
        );
    }

    public static List<ProjectModuleQuestionsDto> projectModulesToProjectModuleQuestionsDto(List<ProjectModule> modules) {
        return modules.stream()
                .map(ModuleMapper::projectModuleToProjectModuleQuestionsDto)
                .collect(Collectors.toList());
    }

    public static ProjectModuleScoreDto projectModuleToProjectModuleScoreDto(int projectId, ProjectModule projectModule) {
        return new ProjectModuleScoreDto(
                projectId,
                projectModule.getId(),
                projectModule.getModule().getName(),
                projectModule.getScore()
        );
    }

    public static List<ProjectModuleScoreDto> projectModulesToProjectModuleScoresDto(int projectId, List<ProjectModule> modules) {
        return modules.stream()
                .map(module -> projectModuleToProjectModuleScoreDto(projectId, module))
                .collect(Collectors.toList());
    }

    public static ProjectModuleEvaluationsDto projectModuleToProjectModuleEvaluationsDto(int projectId, ProjectModule projectModule, List<ProjectModuleEvaluation> evaluations) {
        Map<String, List<ProjectModuleEvaluation>> byEvaluatorId = evaluations.stream()
                .collect(Collectors.groupingBy(evaluation -> evaluation.getEvaluator().getId()));

        List<EvaluationDto> evaluationDtos = byEvaluatorId.values().stream()
                .map(evaluatorEvaluations -> {
                    Account evaluator = evaluatorEvaluations.get(0).getEvaluator();
                    // Averaged over the questions the evaluator actually answered: questions can be
                    // added or retired after an evaluation, so the module's current count may differ
                    int total = evaluatorEvaluations.stream().mapToInt(ProjectModuleEvaluation::getScore).sum();
                    BigDecimal score = BigDecimal.valueOf(total)
                            .divide(BigDecimal.valueOf(evaluatorEvaluations.size()), 2, RoundingMode.HALF_UP);
                    return new EvaluationDto(evaluator.getId(), evaluator.getName() + " " + evaluator.getLastname(), score);
                }).collect(Collectors.toList());

        return new ProjectModuleEvaluationsDto(
                projectId,
                projectModule.getId(),
                projectModule.getModule().getName(),
                evaluationDtos
        );
    }
}
