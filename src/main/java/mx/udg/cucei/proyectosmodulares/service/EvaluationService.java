package mx.udg.cucei.proyectosmodulares.service;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.EvaluationDashboardDto;
import mx.udg.cucei.proyectosmodulares.mapper.EvaluationMapper;
import mx.udg.cucei.proyectosmodulares.model.Account;
import mx.udg.cucei.proyectosmodulares.model.Module;
import mx.udg.cucei.proyectosmodulares.model.Project;
import mx.udg.cucei.proyectosmodulares.model.ProjectModule;
import mx.udg.cucei.proyectosmodulares.model.ProjectModuleEvaluation;
import mx.udg.cucei.proyectosmodulares.repository.ModuleRepository;
import mx.udg.cucei.proyectosmodulares.repository.ProjectModuleEvaluationRepository;
import mx.udg.cucei.proyectosmodulares.repository.ProjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EvaluationService {
    private static final String NOT_AVAILABLE = "NA";
    // Lets Excel detect UTF-8, so accents in names show up correctly
    private static final String UTF8_BOM = "\uFEFF";

    private final ProjectRepository projectRepository;
    private final ModuleRepository moduleRepository;
    private final ProjectModuleEvaluationRepository projectModuleEvaluationRepository;

    public EvaluationDashboardDto getEvaluationDashboard(String presentationSemester) {
        return EvaluationMapper.statusCountsToEvaluationDashboardDto(
                presentationSemester,
                projectRepository.countByStatusForPresentationSemester(presentationSemester)
        );
    }

    /**
     * One row per project and evaluator (a project nobody evaluated yet gets a single row with
     * empty evaluator columns), with one column per module holding its score or NA.
     */
    @Transactional(readOnly = true)
    public String getEvaluationReportCsv(String presentationSemester) {
        List<Project> projects = projectRepository.findByPresentationSemester_SemesterOrderByIdAsc(presentationSemester);
        Map<Integer, List<ProjectModuleEvaluation>> evaluationsByProject = projectModuleEvaluationRepository
                .findByPresentationSemester_Semester(presentationSemester).stream()
                .collect(Collectors.groupingBy(evaluation -> evaluation.getProjectModule().getProject().getId()));

        // Active catalog modules, plus retired ones these projects still reference
        Map<Integer, Module> modulesById = new TreeMap<>();
        moduleRepository.findAllByDeletedAtIsNull().forEach(module -> modulesById.put(module.getId(), module));
        projects.stream()
                .flatMap(project -> modules(project).stream())
                .map(ProjectModule::getModule)
                .filter(Objects::nonNull)
                .forEach(module -> modulesById.putIfAbsent(module.getId(), module));

        StringBuilder csv = new StringBuilder(UTF8_BOM);
        List<String> header = new ArrayList<>(List.of("id", "nombre_proyecto"));
        modulesById.values().forEach(module -> header.add(module.getName()));
        header.addAll(List.of("puntaje_proyecto", "nombre_evaluador", "apellido_evaluador", "correo_evaluador", "puntaje_evaluador"));
        appendRow(csv, header);

        for (Project project : projects) {
            List<ProjectModuleEvaluation> evaluations = evaluationsByProject.getOrDefault(project.getId(), List.of());
            // Scores from a previous semester stay stored until the project is evaluated again,
            // so they're only shown once it has evaluations in this one
            boolean isEvaluated = !evaluations.isEmpty();

            List<String> projectColumns = new ArrayList<>(List.of(String.valueOf(project.getId()), project.getName()));
            Map<Integer, ProjectModule> projectModulesByModuleId = modules(project).stream()
                    .filter(projectModule -> projectModule.getModule() != null)
                    .collect(Collectors.toMap(projectModule -> projectModule.getModule().getId(), projectModule -> projectModule, (first, second) -> first));
            for (Integer moduleId : modulesById.keySet()) {
                ProjectModule projectModule = projectModulesByModuleId.get(moduleId);
                projectColumns.add(isEvaluated && projectModule != null ? score(projectModule.getScore()) : NOT_AVAILABLE);
            }
            projectColumns.add(isEvaluated ? score(project.getScore()) : NOT_AVAILABLE);

            if (!isEvaluated) {
                List<String> row = new ArrayList<>(projectColumns);
                row.addAll(List.of("", "", "", ""));
                appendRow(csv, row);
                continue;
            }

            // Grouped by id: Account's Lombok hashCode would walk its lazy collections
            Map<String, List<ProjectModuleEvaluation>> evaluationsByEvaluatorId = evaluations.stream()
                    .collect(Collectors.groupingBy(evaluation -> evaluation.getEvaluator().getId()));
            List<Account> evaluators = evaluationsByEvaluatorId.values().stream()
                    .map(evaluatorEvaluations -> evaluatorEvaluations.get(0).getEvaluator())
                    .sorted(Comparator.comparing((Account account) -> Objects.toString(account.getLastname(), ""))
                            .thenComparing(account -> Objects.toString(account.getName(), "")))
                    .collect(Collectors.toList());

            for (Account evaluator : evaluators) {
                List<String> row = new ArrayList<>(projectColumns);
                row.add(Objects.toString(evaluator.getName(), ""));
                row.add(Objects.toString(evaluator.getLastname(), ""));
                row.add(Objects.toString(evaluator.getEmail(), ""));
                row.add(score(evaluatorScore(evaluationsByEvaluatorId.get(evaluator.getId()))));
                appendRow(csv, row);
            }
        }

        return csv.toString();
    }

    /** Same formula as the project score, over a single evaluator's answers. */
    private static BigDecimal evaluatorScore(List<ProjectModuleEvaluation> evaluations) {
        List<BigDecimal> moduleAverages = evaluations.stream()
                .collect(Collectors.groupingBy(evaluation -> evaluation.getProjectModule().getId(),
                        Collectors.averagingInt(ProjectModuleEvaluation::getScore)))
                .values().stream()
                .map(average -> BigDecimal.valueOf(average).setScale(2, RoundingMode.HALF_UP))
                .toList();
        if (moduleAverages.isEmpty()) return null;

        BigDecimal averageModuleScore = moduleAverages.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(moduleAverages.size()), 10, RoundingMode.HALF_UP);
        return ProjectService.toProjectScore(averageModuleScore);
    }

    private static List<ProjectModule> modules(Project project) {
        return project.getModules() == null ? List.of() : project.getModules();
    }

    private static String score(BigDecimal score) {
        return score == null ? NOT_AVAILABLE : score.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private static void appendRow(StringBuilder csv, List<String> values) {
        csv.append(values.stream().map(EvaluationService::csv).collect(Collectors.joining(","))).append("\r\n");
    }

    private static String csv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
