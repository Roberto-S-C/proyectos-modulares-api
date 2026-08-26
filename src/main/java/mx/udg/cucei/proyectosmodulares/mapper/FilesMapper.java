package mx.udg.cucei.proyectosmodulares.mapper;

import mx.udg.cucei.proyectosmodulares.dto.FileDetailsDto;
import mx.udg.cucei.proyectosmodulares.dto.FileDto;
import mx.udg.cucei.proyectosmodulares.dto.FileReviewDto;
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
                        file.getUploadedAt(),
                        file.getFileType()
                )
        ).collect(Collectors.toList());
    }

    public static FileDetailsDto fileToFileDetailsDto(ProjectFile file) {
        List<FileReviewDto> reviews = file.getReviews()
                .stream().map(
                        fileReview -> new FileReviewDto(
                               fileReview.getId(),
                               fileReview.getReview(),
                               fileReview.getStatus(),
                               fileReview.getCreatedAt(),
                                fileReview.getAccount().getName() + " " + fileReview.getAccount().getLastname()
                        )
                ).collect(Collectors.toList());
        FileDto fileDto = new FileDto(
                file.getId(),
                file.getUrl(),
                file.getStatus(),
                file.getUploadedAt(),
                file.getFileType()
        );
        return new FileDetailsDto(fileDto, reviews);
    }
}
