package mx.udg.cucei.proyectosmodulares.service;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.CreateModuleDto;
import mx.udg.cucei.proyectosmodulares.dto.ModuleDto;
import mx.udg.cucei.proyectosmodulares.dto.ModuleQuestionsDto;
import mx.udg.cucei.proyectosmodulares.exception.BadRequestException;
import mx.udg.cucei.proyectosmodulares.exception.ResourceNotAvailableException;
import mx.udg.cucei.proyectosmodulares.exception.ResourceNotFoundException;
import mx.udg.cucei.proyectosmodulares.mapper.ModuleMapper;
import mx.udg.cucei.proyectosmodulares.model.Module;
import mx.udg.cucei.proyectosmodulares.model.ModuleQuestion;
import mx.udg.cucei.proyectosmodulares.repository.ModuleQuestionRepository;
import mx.udg.cucei.proyectosmodulares.repository.ModuleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ModuleService {
    public static final String ASPECTOS_GENERALES_MODULE_NAME = "Aspectos Generales";

    private final ModuleRepository moduleRepository;
    private final ModuleQuestionRepository moduleQuestionRepository;

    public List<ModuleDto> getModules() {
        List<ModuleDto> modules = new ArrayList<>();
        moduleRepository.findAllByDeletedAtIsNull().forEach(module -> modules.add(ModuleMapper.moduleToModuleDto(module)));
        return modules;
    }

    public ModuleQuestionsDto getModuleQuestions(int id) {
        Module module = moduleRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("Module " + id + " not found"));

        return ModuleMapper.moduleToModuleQuestionsDto(module);
    }

    @Transactional
    public ModuleQuestionsDto createModule(CreateModuleDto moduleDto) {
        String name = moduleDto.name().trim();
        if (name.isEmpty()) {
            throw new BadRequestException("The module name can't be blank");
        }
        // A retired module's name can be reused
        if (moduleRepository.existsByNameIgnoreCaseAndDeletedAtIsNull(name)) {
            throw new ResourceNotAvailableException("Module " + name + " already exists");
        }

        // Every question is created for this module only, two modules never share a question
        List<String> questions = moduleDto.questions().stream().map(String::trim).toList();
        Set<String> distinctQuestions = new HashSet<>();
        for (String question : questions) {
            if (question.isEmpty()) {
                throw new BadRequestException("Module questions can't be blank");
            }
            if (!distinctQuestions.add(question.toLowerCase())) {
                throw new BadRequestException("Module questions can't be repeated");
            }
        }

        Module module = new Module();
        module.setName(name);
        moduleRepository.save(module);

        List<ModuleQuestion> moduleQuestions = new ArrayList<>();
        for (String question : questions) {
            ModuleQuestion moduleQuestion = new ModuleQuestion();
            moduleQuestion.setQuestion(question);
            moduleQuestion.setModule(module);
            moduleQuestions.add(moduleQuestion);
        }
        moduleQuestionRepository.saveAll(moduleQuestions);
        module.setQuestions(moduleQuestions);

        return ModuleMapper.moduleToModuleQuestionsDto(module);
    }

    public boolean areModulesValid(List<Integer> modules) {
        List<Module> validModules = new ArrayList<Module>();
        moduleRepository.findAllById(modules).forEach(module -> {
            if (module.getDeletedAt() == null) validModules.add(module);
        });

        if (modules.size() == validModules.size()) return true;
        return false;
    }

    /**
     * Every project must include this module. It's seeded via migration since there's no
     * admin CRUD for modules yet - if this throws, the module hasn't been seeded in this environment.
     */
    public Module getAspectosGeneralesModule() {
        return moduleRepository.findByName(ASPECTOS_GENERALES_MODULE_NAME)
                .orElseThrow(() -> new ResourceNotFoundException("The '" + ASPECTOS_GENERALES_MODULE_NAME + "' module is not configured"));
    }
}
