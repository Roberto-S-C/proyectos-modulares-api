package mx.udg.cucei.proyectosmodulares.dto;

public record AccountDto(
    String id,
    String name,
    String lastname,
    String email,
    String role
) {}