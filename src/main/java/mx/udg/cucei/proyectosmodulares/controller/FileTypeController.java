package mx.udg.cucei.proyectosmodulares.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.CreateFileTypeDto;
import mx.udg.cucei.proyectosmodulares.dto.CreateTemplateUploadDto;
import mx.udg.cucei.proyectosmodulares.dto.UpdateFileTypeDto;
import mx.udg.cucei.proyectosmodulares.model.FileType;
import mx.udg.cucei.proyectosmodulares.service.FileTypeService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URL;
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

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public FileType createFileType(@Valid @RequestBody CreateFileTypeDto fileType) {
        return fileTypesService.createFileType(fileType);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public FileType updateFileType(@PathVariable int id, @Valid @RequestBody UpdateFileTypeDto fileType) {
        return fileTypesService.updateFileType(id, fileType);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteFileType(@PathVariable int id) {
        fileTypesService.deleteFileType(id);
    }

    @PostMapping("/{id}/template-upload-url")
    @PreAuthorize("hasRole('ADMIN')")
    public URL createTemplateUploadUrl(@PathVariable int id, @Valid @RequestBody CreateTemplateUploadDto template) {
        return fileTypesService.createTemplateUploadUrl(id, template);
    }
}
