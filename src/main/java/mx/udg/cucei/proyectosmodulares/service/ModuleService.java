package mx.udg.cucei.proyectosmodulares.service;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.ModuleDto;
import mx.udg.cucei.proyectosmodulares.dto.ModuleQuestionsDto;
import mx.udg.cucei.proyectosmodulares.exception.ResourceNotFoundException;
import mx.udg.cucei.proyectosmodulares.mapper.ModuleMapper;
import mx.udg.cucei.proyectosmodulares.model.Module;
import mx.udg.cucei.proyectosmodulares.repository.ModuleRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ModuleService {
    public static final String ASPECTOS_GENERALES_MODULE_NAME = "Aspectos Generales";

    private final ModuleRepository moduleRepository;

    public List<ModuleDto> getModules() {
        List<ModuleDto> modules = new ArrayList<>();
        moduleRepository.findAll().forEach(module -> modules.add(ModuleMapper.moduleToModuleDto(module)));
        return modules;
    }

    public ModuleQuestionsDto getModuleQuestions(int id) {
        Module module = moduleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Module " + id + " not found"));

        return ModuleMapper.moduleToModuleQuestionsDto(module);
    }

    public boolean areModulesValid(List<Integer> modules) {
        List<Module> validModules = new ArrayList<Module>();
        moduleRepository.findAllById(modules).forEach(module -> validModules.add(module));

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
