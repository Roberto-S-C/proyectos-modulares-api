package mx.udg.cucei.proyectosmodulares.service;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.UploadFileDto;
import mx.udg.cucei.proyectosmodulares.model.FileType;
import mx.udg.cucei.proyectosmodulares.repository.FileTypeRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FileTypeService {
    private final FileTypeRepository fileTypeRepository;

    public List<FileType> getFileTypes() {
        List<FileType> fileTypes = new ArrayList<>();
        fileTypeRepository.findAll().forEach(fileTypes::add);
        return fileTypes;
    }

    public boolean isValidMimeType (FileType fileType, UploadFileDto userFile){
        if (fileType.getFormat().equals(userFile.mimeType())) return true;
        return false;
    }
}