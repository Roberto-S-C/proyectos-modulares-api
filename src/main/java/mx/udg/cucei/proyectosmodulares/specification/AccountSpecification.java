package mx.udg.cucei.proyectosmodulares.specification;

import mx.udg.cucei.proyectosmodulares.model.Account;
import org.springframework.data.jpa.domain.Specification;

public class AccountSpecification {
    public static Specification<Account> emailContains(String email) {
        return (root, query, builder) -> {
            if (email == null || email.isBlank()) return builder.conjunction(); // No filtering
            return builder.like(root.get("email"), "%" + email.toLowerCase() + "%");
        };
    }

    public static Specification<Account> hasRole(String role) {
        return (root, query, builder) -> {
            if (role == null || role.isBlank()) return builder.conjunction(); // No filtering
            return builder.equal(root.get("role"), role);
        };
    }
}
