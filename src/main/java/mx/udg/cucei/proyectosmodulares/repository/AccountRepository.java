package mx.udg.cucei.proyectosmodulares.repository;

import mx.udg.cucei.proyectosmodulares.model.Account;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface AccountRepository extends CrudRepository<Account, String>, JpaSpecificationExecutor<Account> {
    public boolean existsByEmail(String email);

    List<Account> findByRoleIn(Collection<String> roles);
}