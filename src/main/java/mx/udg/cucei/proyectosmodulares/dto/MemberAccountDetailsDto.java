package mx.udg.cucei.proyectosmodulares.dto;

public record MemberAccountDetailsDto(
        String id,
        String name,
        String lastname,
        String email,
        String profile_picture,
        String role,
        ProjectDto project
) implements AccountDetailsDto{}

