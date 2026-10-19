package mx.udg.cucei.proyectosmodulares.repository;

import mx.udg.cucei.proyectosmodulares.model.PushToken;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface PushTokenRepository extends CrudRepository<PushToken, Integer> {
    Optional<PushToken> findByToken(String token);

    List<PushToken> findByAccountId(String accountId);

    List<PushToken> findByAccountIdIn(Collection<String> accountIds);

    @Transactional
    void deleteByTokenAndAccountId(String token, String accountId);

    @Transactional
    void deleteByTokenIn(Collection<String> tokens);
}
