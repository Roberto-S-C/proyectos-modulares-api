package mx.udg.cucei.proyectosmodulares.service;

import lombok.RequiredArgsConstructor;
import mx.udg.cucei.proyectosmodulares.exception.ResourceNotFoundException;
import mx.udg.cucei.proyectosmodulares.model.Account;
import mx.udg.cucei.proyectosmodulares.model.PushToken;
import mx.udg.cucei.proyectosmodulares.repository.AccountRepository;
import mx.udg.cucei.proyectosmodulares.repository.PushTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class PushTokenService {
    private final PushTokenRepository pushTokenRepository;
    private final AccountRepository accountRepository;

    /**
     * Called by the app on every sign-in/launch. A token belongs to whoever signed in last on
     * that device, so a token already stored for another account moves to this one; that way a
     * missed sign-out never sends one account's notifications to the next user of the phone.
     */
    @Transactional
    public void registerPushToken(String accountId, String token) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account " + accountId + " not found"));

        PushToken pushToken = pushTokenRepository.findByToken(token).orElseGet(() -> {
            PushToken newToken = new PushToken();
            newToken.setToken(token);
            return newToken;
        });

        pushToken.setAccount(account);
        pushToken.setUpdatedAt(Instant.now());
        pushTokenRepository.save(pushToken);
    }

    /**
     * Called by the app on sign-out, so the device stops receiving this account's notifications.
     * Only removes the token if it still belongs to the caller (another account may have taken
     * it over since); unknown tokens are ignored.
     */
    @Transactional
    public void unregisterPushToken(String accountId, String token) {
        pushTokenRepository.deleteByTokenAndAccountId(token, accountId);
    }
}
