package mx.udg.cucei.proyectosmodulares.repository;

import mx.udg.cucei.proyectosmodulares.dto.AccountDto;
import mx.udg.cucei.proyectosmodulares.model.Account;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface AccountRepository extends CrudRepository<Account, String> {
    public boolean existsByEmail(String email);

    List<Account> findByRoleIn(Collection<String> roles);

    // The lists below select the DTO columns directly: loading Account entities would also load
    // each one's projectMembership (an inverse @OneToOne is always fetched eagerly) and the
    // project behind it, one query per account.

    // An empty email or role means "any"
    @Query("""
            SELECT new mx.udg.cucei.proyectosmodulares.dto.AccountDto(a.id, a.name, a.lastname, a.email, a.role)
            FROM Account a
            WHERE (:email = '' OR a.email LIKE CONCAT('%', :email, '%'))
              AND (:role = '' OR a.role = :role)
            """)
    List<AccountDto> searchAccounts(@Param("email") String email, @Param("role") String role);

    @Query("""
            SELECT new mx.udg.cucei.proyectosmodulares.dto.AccountDto(a.id, a.name, a.lastname, a.email, a.role)
            FROM Account a
            WHERE a.role = 'ALUMNO'
              AND NOT EXISTS (SELECT 1 FROM ProjectMember pm WHERE pm.member = a)
            """)
    List<AccountDto> findAvailableMembers();

    @Query("""
            SELECT new mx.udg.cucei.proyectosmodulares.dto.AccountDto(a.id, a.name, a.lastname, a.email, a.role)
            FROM Account a
            WHERE a.role = 'EVALUADOR' AND a.email LIKE CONCAT('%', :emailDomain)
            """)
    List<AccountDto> findAvailableAdvisors(@Param("emailDomain") String emailDomain);
}