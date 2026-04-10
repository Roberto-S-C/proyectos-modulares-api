package mx.udg.cucei.proyectosmodulares.mapper;

import mx.udg.cucei.proyectosmodulares.dto.ImageDto;
import mx.udg.cucei.proyectosmodulares.model.ProjectImage;

import java.util.List;
import java.util.stream.Collectors;

public class ImagesMapper {
    public static List<ImageDto> projectImagesToImagesDto(List<ProjectImage> projectImages) {
        return projectImages.stream()
                .map(image -> new ImageDto(
                        image.getId(), image.getUrl()
                )).collect(Collectors.toList());
    }
}
