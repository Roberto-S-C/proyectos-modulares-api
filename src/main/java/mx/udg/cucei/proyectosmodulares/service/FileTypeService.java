package mx.udg.cucei.proyectosmodulares.service;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.CreateFileTypeDto;
import mx.udg.cucei.proyectosmodulares.dto.UpdateFileTypeDto;
import mx.udg.cucei.proyectosmodulares.dto.UploadFileDto;
import mx.udg.cucei.proyectosmodulares.exception.BadRequestException;
import mx.udg.cucei.proyectosmodulares.exception.ResourceNotAvailableException;
import mx.udg.cucei.proyectosmodulares.exception.ResourceNotFoundException;
import mx.udg.cucei.proyectosmodulares.model.FileType;
import mx.udg.cucei.proyectosmodulares.repository.FileTypeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class FileTypeService {
    public static final String COVER_FILE_TYPE_NAME = "Portada";
    public static final String IMAGE_FILE_FORMAT = "image/jpeg";

    // jpg and jpeg files are both reported as image/jpeg by pickers/browsers - there's no
    // separate "image/jpg" mime type - so this covers jpg, jpeg and png as requested.
    private static final Set<String> IMAGE_MIME_TYPES = Set.of("image/jpeg", "image/png");

    private final FileTypeRepository fileTypeRepository;
    private final ProjectFileService projectFileService;

    public List<FileType> getFileTypes() {
        List<FileType> fileTypes = new ArrayList<>();
        fileTypeRepository.findAll().forEach(fileTypes::add);
        return fileTypes;
    }

    @Transactional
    public FileType createFileType(CreateFileTypeDto dto) {
        String name = dto.name().trim();
        if (fileTypeRepository.existsByNameIgnoreCase(name)) {
            throw new ResourceNotAvailableException("File type " + name + " already exists");
        }

        FileType fileType = new FileType();
        fileType.setName(name);
        fileType.setFormat(dto.format());
        fileTypeRepository.save(fileType);

        // Every project that isn't APROVADO yet has to provide the new file
        projectFileService.createProjectFilesForFileType(fileType);

        return fileType;
    }

    @Transactional
    public FileType updateFileType(int id, UpdateFileTypeDto dto) {
        FileType fileType = fileTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("File type " + id + " not found"));

        String name = dto.name().trim();
        if (COVER_FILE_TYPE_NAME.equals(fileType.getName()) && !COVER_FILE_TYPE_NAME.equals(name)) {
            throw new BadRequestException("The " + COVER_FILE_TYPE_NAME + " file type can't be renamed");
        }
        if (fileTypeRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ResourceNotAvailableException("File type " + name + " already exists");
        }

        fileType.setName(name);
        fileType.setFormat(dto.format());
        return fileTypeRepository.save(fileType);
    }

    public boolean isValidMimeType (FileType fileType, UploadFileDto userFile){
        if (IMAGE_FILE_FORMAT.equals(fileType.getFormat())) {
            return IMAGE_MIME_TYPES.contains(userFile.mimeType());
        }
        return fileType.getFormat().equals(userFile.mimeType());
    }

    public boolean isImageMimeType(String mimeType) {
        return IMAGE_MIME_TYPES.contains(mimeType);
    }
}
