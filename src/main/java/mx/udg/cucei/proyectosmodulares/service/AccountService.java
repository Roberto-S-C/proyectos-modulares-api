package mx.udg.cucei.proyectosmodulares.service;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.AccountDetailsDto;
import mx.udg.cucei.proyectosmodulares.dto.AccountDto;
import mx.udg.cucei.proyectosmodulares.dto.CreateAccountDto;
import mx.udg.cucei.proyectosmodulares.exception.BadRequestException;
import mx.udg.cucei.proyectosmodulares.exception.ResourceNotFoundException;
import mx.udg.cucei.proyectosmodulares.mapper.AccountMapper;
import mx.udg.cucei.proyectosmodulares.model.Account;
import mx.udg.cucei.proyectosmodulares.repository.AccountRepository;
import mx.udg.cucei.proyectosmodulares.specification.AccountSpecification;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AccountService {
    private final AccountRepository accountRepository;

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


    public List<AccountDto> searchAccounts(String email, String role) {
        Specification<Account> spec = Specification
                .where(AccountSpecification.emailContains(email)
                .and(AccountSpecification.hasRole(role))
        );

        return AccountMapper.accountsToAccountsDto(accountRepository.findAll(spec));
    }

    public List<AccountDto> availableMembers() {
        return AccountMapper.accountsToAccountsDto(
                accountRepository.findAll(AccountSpecification.availableMembers())
        );
    }

    public List<AccountDto> availableAdvisors(String presentationSemester) {
        return AccountMapper.accountsToAccountsDto(
                accountRepository.findAll(AccountSpecification.availableAdvisors(presentationSemester))
        );
    }
    public boolean isAdvisor (Account account) {
        return account.getEmail().endsWith("@academicos.udg.mx");
    }

    public boolean isAdvisorAvailable (Account account, String presentationSemester) {
        List<AccountDto> availableAdvisors = availableAdvisors(presentationSemester);
        return availableAdvisors.stream()
                .filter(advisor -> advisor.id().equals(account.getId()))
                .findAny().isPresent();
    }
}
