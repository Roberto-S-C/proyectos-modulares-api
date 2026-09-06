package mx.udg.cucei.proyectosmodulares.mapper;

import mx.udg.cucei.proyectosmodulares.dto.FileDto;
import mx.udg.cucei.proyectosmodulares.model.ProjectFile;

import java.util.List;
import java.util.stream.Collectors;

public class FilesMapper {
    public static List<FileDto> filesToFilesDto(List<ProjectFile> files) {
        return files.stream().map(
                file -> fileToFileDto(file)
        ).collect(Collectors.toList());
    }

    public static FileDto fileToFileDto(ProjectFile file) {
        return new FileDto(
                file.getId(),
                file.getUrl(),
                file.getStatus(),
                file.getUploadedAt(),
                file.getFileType()
        );
    }
}
