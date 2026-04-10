package mx.udg.cucei.proyectosmodulares.controller;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.model.FileType;
import mx.udg.cucei.proyectosmodulares.service.FileTypeService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/filetypes")
@RequiredArgsConstructor
public class FileTypeController {
    private final FileTypeService fileTypesService;

    @GetMapping
    public List<FileType> getFileTypes() {
        return fileTypesService.getFileTypes();
    }
}
