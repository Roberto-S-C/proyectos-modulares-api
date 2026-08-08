package mx.udg.cucei.proyectosmodulares.dto;

import java.util.Optional;

public record MemberAccountDetailsDto(
        String id,
        String name,
        String lastname,
        String email,
        String profile_picture,
        String role,
        Optional<ProjectDto> project
) implements AccountDetailsDto{}

