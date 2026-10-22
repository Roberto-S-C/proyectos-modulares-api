package mx.udg.cucei.proyectosmodulares.service;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.AccountDetailsDto;
import mx.udg.cucei.proyectosmodulares.dto.AccountDto;
import mx.udg.cucei.proyectosmodulares.dto.CreateAccountDto;
import mx.udg.cucei.proyectosmodulares.dto.UpdateAccountRoleDto;
import mx.udg.cucei.proyectosmodulares.exception.BadRequestException;
import mx.udg.cucei.proyectosmodulares.exception.ResourceNotAvailableException;
import mx.udg.cucei.proyectosmodulares.exception.ResourceNotFoundException;
import mx.udg.cucei.proyectosmodulares.mapper.AccountMapper;
import mx.udg.cucei.proyectosmodulares.model.Account;
import mx.udg.cucei.proyectosmodulares.repository.AccountRepository;
import mx.udg.cucei.proyectosmodulares.specification.AccountSpecification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AccountService {
    private final AccountRepository accountRepository;
    private final NotificationService notificationService;

    public AccountDetailsDto getAccountDetails(String id) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Account " + id + " not found"));

        return AccountMapper.accountToAccountDetailsDto(account);
    }

    public CreateAccountDto createAccount(CreateAccountDto newAccount) {
       if (accountRepository.existsByEmail(newAccount.email())) {
           throw new BadRequestException("Account already exists");
       }

       Account account = AccountMapper.createAccountDtoToAccount(newAccount);
       accountRepository.save(account);

       return newAccount;
    }


    /**
     * ADMIN-only. An ADMIN can't change their own role (so the last ADMIN can't lock everyone
     * out), and accounts already tied to a project as member, advisor or evaluator keep their
     * role, since those links depend on it.
     */
    @Transactional
    public AccountDetailsDto updateAccountRole(String id, UpdateAccountRoleDto roleDto, String adminId) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Account " + id + " not found"));

        if (account.getId().equals(adminId)) {
            throw new ResourceNotAvailableException("You can't change your own role");
        }

        boolean isLinkedToProject = account.getProjectMembership() != null
                || (account.getAdvisedProjects() != null && !account.getAdvisedProjects().isEmpty())
                || (account.getEvaluatedProjects() != null && !account.getEvaluatedProjects().isEmpty());
        if (isLinkedToProject) {
            throw new ResourceNotAvailableException("Account " + id + " is linked to a project and its role can't be changed");
        }

        String previousRole = account.getRole();
        account.setRole(roleDto.role());
        accountRepository.save(account);

        if (!roleDto.role().equals(previousRole)) {
            notificationService.notifyAccounts(List.of(account), "Rol actualizado",
                    "Tu rol cambió de " + previousRole + " a " + roleDto.role() + ".");
        }

        return AccountMapper.accountToAccountDetailsDto(account);
    }

    public List<AccountDto> searchAccounts(String email, String role) {
        return accountRepository.searchAccounts(
                email == null ? "" : email.toLowerCase(),
                role == null ? "" : role
        );
    }

    public List<AccountDto> availableMembers() {
        return accountRepository.findAvailableMembers();
    }

    public List<AccountDto> availableAdvisors() {
        return accountRepository.findAvailableAdvisors(AccountSpecification.ADVISOR_EMAIL_DOMAIN);
    }
    public boolean isAdvisor (Account account) {
        return account.getEmail().endsWith(AccountSpecification.ADVISOR_EMAIL_DOMAIN);
    }

    public boolean isAdvisorAvailable (Account account) {
        List<AccountDto> availableAdvisors = availableAdvisors();
        return availableAdvisors.stream()
                .filter(advisor -> advisor.id().equals(account.getId()))
                .findAny().isPresent();
    }
}
