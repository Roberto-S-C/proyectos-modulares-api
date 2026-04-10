package mx.udg.cucei.proyectosmodulares.dto;

public record CreateAccountDto(
    String id,
    String name,
    String lastname,
    String email,
    String profile_picture
) {}

