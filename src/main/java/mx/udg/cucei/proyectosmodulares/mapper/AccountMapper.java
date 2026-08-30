package mx.udg.cucei.proyectosmodulares.mapper;

import mx.udg.cucei.proyectosmodulares.dto.*;
import mx.udg.cucei.proyectosmodulares.exception.BadRequestException;
import mx.udg.cucei.proyectosmodulares.model.Account;
import mx.udg.cucei.proyectosmodulares.model.ProjectEvaluator;
import mx.udg.cucei.proyectosmodulares.model.ProjectMember;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class AccountMapper {
    public static AccountDetailsDto accountToAccountDetailsDto(Account account) {
        AccountDetailsDto accountDetails;

        switch (account.getRole()){
            case "USUARIO" -> accountDetails = new UserAccountDetailsDto(
                    account.getId(),
                    account.getName(),
                    account.getLastname(),
                    account.getEmail(),
                    account.getProfilePicture(),
                    account.getRole()
            );
            case "ALUMNO" -> accountDetails = new MemberAccountDetailsDto(
                    account.getId(),
                    account.getName(),
                    account.getLastname(),
                    account.getEmail(),
                    account.getProfilePicture(),
                    account.getRole(),
                    Optional.ofNullable(account.getProjectMembership())
                            .map(pm -> ProjectMapper.projectToProjectDto(pm.getProject()))
            );
            case "EVALUADOR" -> accountDetails = new EvaluatorAccountDetailsDto(
                    account.getId(),
                    account.getName(),
                    account.getLastname(),
                    account.getEmail(),
                    account.getRole(),
                    account.getProfilePicture(),
                    account.getAdvisedProjects().stream().map(
                            project -> ProjectMapper.projectToProjectDto(project)
                    ).collect(Collectors.toList()),
                    ProjectMapper.projectEvaluationsToProjectsDto(account.getEvaluatedProjects())
            );
            case "ADMIN" -> accountDetails = new AdminAccountDetailsDto(
                    account.getId(),
                    account.getName(),
                    account.getLastname(),
                    account.getEmail(),
                    account.getProfilePicture(),
                    account.getRole()
            );
            default -> throw new BadRequestException("Unable to retrieve Account Details");
        }

        return accountDetails;
    }

    public static Account createAccountDtoToAccount(CreateAccountDto accountDto) {
        Account account = new Account();

        account.setId(accountDto.id());
        account.setName(accountDto.name());
        account.setLastname(accountDto.lastname());
        account.setEmail(accountDto.email());
        account.setProfilePicture(accountDto.profile_picture());
        account.setRole("USUARIO");

        return account;
    }

    public static AccountDto accountToAccountDto(Account account) {
        return new AccountDto(
                account.getId(),
                account.getName(),
                account.getLastname(),
                account.getEmail(),
                account.getRole()
        );
    }

    public static List<AccountDto> accountsToAccountsDto(List<Account> accounts) {
        return accounts.stream()
                .map(account -> AccountMapper.accountToAccountDto(account))
                .collect(Collectors.toList());
    }


    public static List<AccountDto> projectMembersToAccountDto(List<ProjectMember> members) {
        List<AccountDto> projectMembers = members.stream()
                .map(member -> accountToAccountDto(member.getMember()))
                .collect(Collectors.toList());

        return projectMembers;
    }

    public static List<AccountDto> projectEvaluatorsToAccountDto(List<ProjectEvaluator> evaluators) {
        List<AccountDto> projectEvaluators = evaluators.stream()
                .map(evaluator-> accountToAccountDto(evaluator.getEvaluator()))
                .collect(Collectors.toList());

        return projectEvaluators;
    }

}
