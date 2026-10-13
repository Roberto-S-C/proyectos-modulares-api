package mx.udg.cucei.proyectosmodulares.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.AccountDetailsDto;
import mx.udg.cucei.proyectosmodulares.dto.AccountDto;
import mx.udg.cucei.proyectosmodulares.dto.CreateAccountDto;
import mx.udg.cucei.proyectosmodulares.dto.UpdateAccountRoleDto;
import mx.udg.cucei.proyectosmodulares.service.AccountService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/accounts")
@RequiredArgsConstructor
public class AccountController {
    private final AccountService accountService;

    @GetMapping("{id}")
    public AccountDetailsDto getAccountDetails(@PathVariable String id) {
        return accountService.getAccountDetails(id);
    }

    @PatchMapping("{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public AccountDetailsDto updateAccountRole(@AuthenticationPrincipal Jwt jwt, @PathVariable String id, @Valid @RequestBody UpdateAccountRoleDto roleDto) {
        return accountService.updateAccountRole(id, roleDto, jwt.getSubject());
    }

    @GetMapping
    public List<AccountDto> searchAccounts(
            @RequestParam(required = false)String email,
            @RequestParam(required = false)String role
    ) {
        return accountService.searchAccounts(email, role);
    }

    @PostMapping
    public CreateAccountDto createAccount(@RequestBody CreateAccountDto newAccount) {
        return accountService.createAccount(newAccount);
    }

    @GetMapping("available-members")
    @PreAuthorize("hasAnyRole('ALUMNO')")
    public  List<AccountDto> getAvailableMembers() {
        return accountService.availableMembers();
    }

    @GetMapping("available-advisors")
    @PreAuthorize("hasAnyRole('ALUMNO')")
    public  List<AccountDto> getAvailableAdvisors() {
        return accountService.availableAdvisors();
    }
}
