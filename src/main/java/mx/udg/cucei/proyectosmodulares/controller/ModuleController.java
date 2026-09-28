package mx.udg.cucei.proyectosmodulares.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.CreateModuleDto;
import mx.udg.cucei.proyectosmodulares.dto.ModuleDto;
import mx.udg.cucei.proyectosmodulares.dto.ModuleQuestionsDto;
import mx.udg.cucei.proyectosmodulares.service.ModuleService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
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

    @GetMapping
    public List<ModuleDto> getModules() {
        return moduleService.getModules();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ModuleQuestionsDto createModule(@Valid @RequestBody CreateModuleDto module) {
        return moduleService.createModule(module);
    }

    @GetMapping("/{id}/questions")
    @PreAuthorize("hasRole('ADMIN')")
    public ModuleQuestionsDto getModuleQuestions(@PathVariable int id) {
        return moduleService.getModuleQuestions(id);
    }
}
