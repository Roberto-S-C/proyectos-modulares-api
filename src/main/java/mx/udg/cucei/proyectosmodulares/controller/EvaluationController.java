package mx.udg.cucei.proyectosmodulares.controller;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.EvaluationDashboardDto;
import mx.udg.cucei.proyectosmodulares.service.EvaluationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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
}
