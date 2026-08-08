package mx.udg.cucei.proyectosmodulares.mapper;

import mx.udg.cucei.proyectosmodulares.dto.FileDto;
import mx.udg.cucei.proyectosmodulares.model.ProjectFile;

import java.util.List;
import java.util.stream.Collectors;

public class FilesMapper {
    public static List<FileDto> filesToFilesDto(List<ProjectFile> files) {
        return files.stream().map(
                file -> new FileDto(
                        file.getId(),
                        file.getUrl(),
                        file.getStatus(),
                        file.getFileType()
                )
        ).collect(Collectors.toList());
    }



}
