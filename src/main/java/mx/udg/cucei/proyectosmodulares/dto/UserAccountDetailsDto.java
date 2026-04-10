package mx.udg.cucei.proyectosmodulares.dto;

public record UserAccountDetailsDto(
    String id,
    String name,
    String lastname,
    String email,
    String profile_picture,
    String role
) implements AccountDetailsDto{}



