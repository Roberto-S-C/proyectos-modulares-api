package mx.udg.cucei.proyectosmodulares.dto;

public record UserAccountDetailsDto(
    String id,
    String name,
    String lastname,
    String email,
    String profilePicture,
    String role
) implements AccountDetailsDto{}



