package mx.udg.cucei.proyectosmodulares.mapper;

import mx.udg.cucei.proyectosmodulares.dto.PresentationSemesterDto;
import mx.udg.cucei.proyectosmodulares.model.PresentationSemester;

import java.util.List;
import java.util.stream.Collectors;

public class PresentationSemesterMapper {
    public static PresentationSemesterDto presentationSemesterToDto(PresentationSemester presentationSemester) {
        return new PresentationSemesterDto(
                presentationSemester.getId(),
                presentationSemester.getSemester(),
                presentationSemester.getPreevaluationDate(),
                presentationSemester.getEvaluationDate()
        );
    }

    public static List<PresentationSemesterDto> presentationSemestersToDto(List<PresentationSemester> presentationSemesters) {
        return presentationSemesters.stream()
                .map(PresentationSemesterMapper::presentationSemesterToDto)
                .collect(Collectors.toList());
    }
}
