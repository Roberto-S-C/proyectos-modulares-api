package mx.udg.cucei.proyectosmodulares.controller;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.EvaluationDashboardDto;
import mx.udg.cucei.proyectosmodulares.service.EvaluationService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/evaluations")
@RequiredArgsConstructor
public class EvaluationController {
    private final EvaluationService evaluationService;

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    public EvaluationDashboardDto getEvaluationDashboard(
            @RequestParam String presentationSemester) {
        return evaluationService.getEvaluationDashboard(presentationSemester);
    }

    @GetMapping(value = "/report", produces = "text/csv")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> getEvaluationReport(
            @RequestParam String presentationSemester) {
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"evaluaciones_" + presentationSemester + ".csv\"")
                .body(evaluationService.getEvaluationReportCsv(presentationSemester));
    }
}
