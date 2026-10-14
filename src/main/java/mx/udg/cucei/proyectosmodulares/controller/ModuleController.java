package mx.udg.cucei.proyectosmodulares.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.CreateModuleDto;
import mx.udg.cucei.proyectosmodulares.dto.ModuleDto;
import mx.udg.cucei.proyectosmodulares.dto.ModuleQuestionsDto;
import mx.udg.cucei.proyectosmodulares.dto.SaveModuleQuestionDto;
import mx.udg.cucei.proyectosmodulares.service.ModuleService;
import mx.udg.cucei.proyectosmodulares.service.ProjectService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/modules")
@RequiredArgsConstructor
public class ModuleController {
    private final ModuleService moduleService;
    // Deleting a module or a question changes the status and score of the projects that had it
    private final ProjectService projectService;

    @GetMapping
    public List<ModuleDto> getModules() {
        return moduleService.getModules();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ModuleQuestionsDto createModule(@Valid @RequestBody CreateModuleDto module) {
        return moduleService.createModule(module);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteModule(@PathVariable int id) {
        projectService.deleteModule(id);
    }

    @GetMapping("/{id}/questions")
    @PreAuthorize("hasRole('ADMIN')")
    public ModuleQuestionsDto getModuleQuestions(@PathVariable int id) {
        return moduleService.getModuleQuestions(id);
    }

    @PostMapping("/{id}/questions")
    @PreAuthorize("hasRole('ADMIN')")
    public ModuleQuestionsDto addModuleQuestion(@PathVariable int id, @Valid @RequestBody SaveModuleQuestionDto question) {
        return moduleService.addModuleQuestion(id, question);
    }

    @PatchMapping("/{id}/questions/{questionId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ModuleQuestionsDto updateModuleQuestion(@PathVariable int id, @PathVariable int questionId,
                                                   @Valid @RequestBody SaveModuleQuestionDto question) {
        return moduleService.updateModuleQuestion(id, questionId, question);
    }

    // Deleting a question changes the scores of the projects that were evaluated with it
    @DeleteMapping("/{id}/questions/{questionId}")
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteModuleQuestion(@PathVariable int id, @PathVariable int questionId) {
        projectService.deleteModuleQuestion(id, questionId);
    }
}
