package mx.udg.cucei.proyectosmodulares.controller;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.dto.AccountDetailsDto;
import mx.udg.cucei.proyectosmodulares.dto.AccountDto;
import mx.udg.cucei.proyectosmodulares.dto.CreateAccountDto;
import mx.udg.cucei.proyectosmodulares.service.AccountService;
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
}
