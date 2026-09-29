package mx.udg.cucei.proyectosmodulares.specification;

import jakarta.persistence.criteria.JoinType;
import mx.udg.cucei.proyectosmodulares.model.Account;
import org.springframework.data.jpa.domain.Specification;

public class AccountSpecification {
    public static final String ADVISOR_EMAIL_DOMAIN = "@academicos.udg.mx";

    public static Specification<Account> emailContains(String email) {
        return (root, query, builder) -> {
            if (email == null || email.isBlank()) return builder.conjunction();
            return builder.like(root.get("email"), "%" + email.toLowerCase() + "%");
        };
    }

    public static Specification<Account> hasRole(String role) {
        return (root, query, builder) -> {
            if (role == null || role.isBlank()) return builder.conjunction();
            return builder.equal(root.get("role"), role);
        };
    }

    public static Specification<Account> availableMembers() {
        return (root, query, builder) -> {
            var membership = root.join("projectMembership", JoinType.LEFT);
            return builder.and(
                builder.equal(root.get("role"), "ALUMNO"),
                builder.isNull(membership.get("id"))
            );
        };
    }

    public static Specification<Account> availableAdvisors() {
        return (root, query, builder) -> builder.and(
            builder.equal(root.get("role"), "EVALUADOR"),
            builder.like(root.get("email"), "%" + ADVISOR_EMAIL_DOMAIN)
        );
    }
}
