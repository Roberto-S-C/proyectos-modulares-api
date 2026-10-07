package mx.udg.cucei.proyectosmodulares.mapper;

import mx.udg.cucei.proyectosmodulares.dto.PreevaluationCommentDto;
import mx.udg.cucei.proyectosmodulares.model.PreevaluationComment;

import java.util.List;
import java.util.stream.Collectors;

public class PreevaluationCommentMapper {
    public static PreevaluationCommentDto preevaluationCommentToDto(PreevaluationComment comment) {
        return new PreevaluationCommentDto(
                comment.getId(),
                comment.getComment(),
                comment.getCreatedAt(),
                comment.getAccount().getName() + " " + comment.getAccount().getLastname(),
                comment.getPresentationSemester().getSemester()
        );
    }

    public static List<PreevaluationCommentDto> preevaluationCommentsToDto(List<PreevaluationComment> comments) {
        return comments.stream()
                .map(PreevaluationCommentMapper::preevaluationCommentToDto)
                .collect(Collectors.toList());
    }
}
