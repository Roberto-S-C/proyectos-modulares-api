package mx.udg.cucei.proyectosmodulares.service;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.ModuleDto;
import mx.udg.cucei.proyectosmodulares.dto.ModuleQuestionsDto;
import mx.udg.cucei.proyectosmodulares.exception.ResourceNotFoundException;
import mx.udg.cucei.proyectosmodulares.mapper.ModuleMapper;
import mx.udg.cucei.proyectosmodulares.repository.ModuleRepository;
import mx.udg.cucei.proyectosmodulares.model.Module;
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

    public ModuleQuestionsDto getModuleQuestions(int id) {
        Module module = moduleRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Módulo " + id + "no existe"));
        return ModuleMapper.moduleToModuleQuestionsDto(module);
    }
}
