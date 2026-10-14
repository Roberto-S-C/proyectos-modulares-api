package mx.udg.cucei.proyectosmodulares.service;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.CreateFileTypeDto;
import mx.udg.cucei.proyectosmodulares.dto.CreateTemplateUploadDto;
import mx.udg.cucei.proyectosmodulares.dto.UpdateFileTypeDto;
import mx.udg.cucei.proyectosmodulares.dto.UploadFileDto;
import mx.udg.cucei.proyectosmodulares.exception.BadRequestException;
import mx.udg.cucei.proyectosmodulares.exception.ResourceNotAvailableException;
import mx.udg.cucei.proyectosmodulares.exception.ResourceNotFoundException;
import mx.udg.cucei.proyectosmodulares.integration.fileStorage.S3Service;
import mx.udg.cucei.proyectosmodulares.model.FileType;
import mx.udg.cucei.proyectosmodulares.model.ProjectFile;
import mx.udg.cucei.proyectosmodulares.repository.FileTypeRepository;
import mx.udg.cucei.proyectosmodulares.repository.ProjectFileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.net.URL;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class FileTypeService {
    public static final String COVER_FILE_TYPE_NAME = "Portada";
    public static final String IMAGE_FILE_FORMAT = "image/jpeg";
    // Shared cover image every project starts with, it's never deleted from S3
    public static final String DEFAULT_COVER_KEY = "default_project.jpg";

    // jpg and jpeg files are both reported as image/jpeg by pickers/browsers - there's no
    // separate "image/jpg" mime type - so this covers jpg, jpeg and png as requested.
    private static final Set<String> IMAGE_MIME_TYPES = Set.of("image/jpeg", "image/png");

    private static final String TEMPLATES_PREFIX = "templates/";
    // Anything that isn't alphanumeric, a dot, dash or underscore becomes an underscore - this
    // keeps the resulting S3 key (and the CloudFront URL built from it) free of characters like
    // spaces that would otherwise need percent-encoding by every consumer.
    private static final Pattern UNSAFE_FILENAME_CHARACTERS = Pattern.compile("[^A-Za-z0-9._-]+");

    private final FileTypeRepository fileTypeRepository;
    private final ProjectFileService projectFileService;
    private final ProjectFileRepository projectFileRepository;
    private final S3Service s3Service;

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

    /**
     * ADMIN-only: deletes a file type along with every project's file of that type (and their
     * reviews, through the FK cascade), whatever the project's status. The template and the
     * uploaded objects are removed from S3 once the deletion is committed, so a rollback never
     * leaves rows pointing at missing objects.
     */
    @Transactional
    public void deleteFileType(int id) {
        FileType fileType = fileTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("File type " + id + " not found"));

        // Every project's cover image comes from this file type
        if (COVER_FILE_TYPE_NAME.equals(fileType.getName())) {
            throw new ResourceNotAvailableException("The " + COVER_FILE_TYPE_NAME + " file type can't be deleted");
        }

        List<ProjectFile> projectFiles = projectFileRepository.findByFileTypeId(id);
        List<String> keysToDelete = new ArrayList<>();
        projectFiles.stream()
                .map(ProjectFile::getUrl)
                .filter(this::isStoredObjectKey)
                .forEach(keysToDelete::add);
        if (isStoredObjectKey(fileType.getUrl())) {
            keysToDelete.add(fileType.getUrl());
        }

        projectFileRepository.deleteAll(projectFiles);
        fileTypeRepository.delete(fileType);

        if (!keysToDelete.isEmpty()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    s3Service.deleteObjects(keysToDelete);
                }
            });
        }
    }

    // Missing files have an empty key, and the default cover is shared by every project
    private boolean isStoredObjectKey(String key) {
        return key != null && !key.isBlank() && !DEFAULT_COVER_KEY.equals(key);
    }

    /**
     * Templates are admin-only, always public (served straight from CloudFront, no signed
     * url), and don't need to match the file type's own format - a PDF-typed slot can have a
     * .docx template. No project_files row is created and no mime/malware check runs for these.
     */
    @Transactional
    public URL createTemplateUploadUrl(int fileTypeId, CreateTemplateUploadDto dto) {
        FileType fileType = fileTypeRepository.findById(fileTypeId)
                .orElseThrow(() -> new ResourceNotFoundException("File type " + fileTypeId + " not found"));

        // Strips any path-like prefix from the client-supplied name (defense in depth - this
        // endpoint is admin-only, but the name still ends up directly in an S3 key), then
        // replaces unsafe characters (spaces, accents, etc.) so the key never needs encoding.
        String baseFileName = Paths.get(dto.fileName()).getFileName().toString();
        String sanitizedFileName = UNSAFE_FILENAME_CHARACTERS.matcher(baseFileName).replaceAll("_");

        String previousKey = fileType.getUrl();

        // The stored key keeps the file's original name (after the uuid) so a download can use
        // it verbatim, rather than the file type's own name or id.
        String fileKey = TEMPLATES_PREFIX + UUID.randomUUID() + "-" + sanitizedFileName;
        fileType.setUrl(fileKey);
        fileTypeRepository.save(fileType);

        if (previousKey != null && !previousKey.isBlank()) {
            s3Service.deleteObject(previousKey);
        }

        return s3Service.createPresignedUrl(fileKey, dto.mimeType(), dto.size());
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
