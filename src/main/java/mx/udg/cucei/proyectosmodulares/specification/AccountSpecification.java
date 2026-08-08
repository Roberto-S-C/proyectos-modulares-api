package mx.udg.cucei.proyectosmodulares.specification;

import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Subquery;
import mx.udg.cucei.proyectosmodulares.model.Account;
import mx.udg.cucei.proyectosmodulares.model.Project;
import org.springframework.data.jpa.domain.Specification;

public class AccountSpecification {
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

    public static Specification<Account> availableAdvisors(String semester) {
        return (root, query, builder) -> {
            Subquery<String> subquery = query.subquery(String.class);
            var projectRoot = subquery.from(Project.class);
            subquery.select(projectRoot.get("advisor").get("id"))
                    .where(builder.equal(projectRoot.get("presentationDate"), semester));

            return builder.and(
                builder.like(root.get("role"), "EVALUADOR"),
                builder.not(root.get("id").in(subquery))
            );
        };
    }
}
