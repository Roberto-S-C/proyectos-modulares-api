package mx.udg.cucei.proyectosmodulares.dto;

public sealed interface AccountDetailsDto
        permits UserAccountDetailsDto, MemberAccountDetailsDto, EvaluatorAccountDetailsDto, AdminAccountDetailsDto
{}