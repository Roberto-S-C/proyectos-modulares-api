package mx.udg.cucei.proyectosmodulares.mapper;

import mx.udg.cucei.proyectosmodulares.dto.FileReviewDto;
import mx.udg.cucei.proyectosmodulares.model.FileReview;

import java.util.List;
import java.util.stream.Collectors;

public class FileReviewMapper {
    public static FileReviewDto fileReviewToFileReviewDto(FileReview fileReview){
        return new FileReviewDto(
                fileReview.getId(),
                fileReview.getReview(),
                fileReview.getStatus(),
                fileReview.getCreatedAt(),
                fileReview.getAccount().getName() + " " + fileReview.getAccount().getLastname()
        );
    }

    public static List<FileReviewDto> fileReviewsToFileReviewsDto(List<FileReview> reviews) {
        List<FileReviewDto> reviewsDto = reviews.stream().map(review -> fileReviewToFileReviewDto(review))
                .collect(Collectors.toList());
        return reviewsDto;
    }
}
