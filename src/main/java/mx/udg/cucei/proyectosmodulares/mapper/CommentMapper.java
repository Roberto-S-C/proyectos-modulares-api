package mx.udg.cucei.proyectosmodulares.mapper;

import mx.udg.cucei.proyectosmodulares.dto.CommentDto;
import mx.udg.cucei.proyectosmodulares.model.Comment;

import java.util.List;
import java.util.stream.Collectors;

public class CommentMapper {
    public static CommentDto commentToCommentDto(Comment comment) {
        return new CommentDto(
                comment.getId(),
                comment.getContent(),
                comment.getSender().getId(),
                comment.getSender().getName(),
                comment.getSender().getLastname()
        );
    }

    public static List<CommentDto> commentsToCommentsDto(List<Comment> comments) {
        List<CommentDto> commentsDto = comments.stream()
                .map(comment -> CommentMapper.commentToCommentDto(comment))
                .collect(Collectors.toList());

        return commentsDto;
    }
}
