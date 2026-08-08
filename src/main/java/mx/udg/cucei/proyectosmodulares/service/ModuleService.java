package mx.udg.cucei.proyectosmodulares.service;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.ModuleDto;
import mx.udg.cucei.proyectosmodulares.mapper.ModuleMapper;
import mx.udg.cucei.proyectosmodulares.model.Module;
import mx.udg.cucei.proyectosmodulares.repository.ModuleRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ModuleService {
    private final ModuleRepository moduleRepository;

    public List<ModuleDto> getModules() {
        List<ModuleDto> modules = new ArrayList<>();
        moduleRepository.findAll().forEach(module -> modules.add(ModuleMapper.moduleToModuleDto(module)));
        return modules;
    }

    public boolean areModulesValid(List<Integer> modules) {
        List<Module> validModules = new ArrayList<Module>();
        moduleRepository.findAllById(modules).forEach(module -> validModules.add(module));

        if (modules.size() == validModules.size()) return true;
        return false;
    }
}
