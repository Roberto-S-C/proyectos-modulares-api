package mx.udg.cucei.proyectosmodulares.dto;

import java.util.List;

public record ProjectMembersDto(
        int id,
        String name,
        AccountDto advisor,
        List<AccountDto> members,
        List<ImageDto> images
//        List<AccountDto> evaluators
) {}

