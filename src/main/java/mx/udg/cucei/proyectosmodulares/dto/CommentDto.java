package mx.udg.cucei.proyectosmodulares.dto;

public record CommentDto(
        int id,
        String content,
        String sender_id,
        String sender_name,
        String sender_lastname
) {}



