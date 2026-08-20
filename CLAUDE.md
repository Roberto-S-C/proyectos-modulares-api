# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Academic project management system for Universidad de Guadalajara (CUCEI). Enables students, advisors, and evaluators to manage modular projects — tracking submissions, evaluations, comments, and module progress.

## Commands

```bash
# Build
mvnw clean package

# Run locally
mvnw spring-boot:run

# Run tests
mvnw test

# Run a single test class
mvnw test -Dtest=ClassName

# Package application
mvnw package -Dmaven.test.skip

# Database Migration
mvnw flyway:migrate -Dflyway.url="" -Dflyway.user="" -Dflyway.password=""
```

## Architecture

**Stack:** Spring Boot 4 · Spring Data JPA · Spring Security 6 + OAuth2 Resource Server · PostgreSQL · Java 21 · Lombok

**Package root:** `mx.udg.cucei.proyectosmodulares`

**Layers:**

| Layer | Package | Role |
|---|---|---|
| Controllers | `controller/` | REST endpoints — thin, delegate to services |
| Services | `service/` | Business logic |
| Repositories | `repository/` | Spring Data JPA (`CrudRepository`) |
| Models | `model/` | JPA entities |
| DTOs | `dto/` | Java Records used as immutable transfer objects |
| Mappers | `mapper/` | Static helpers converting entities → DTOs |

**Key entities:** `Account`, `Project`, `ProjectMember`, `ProjectEvaluator`, `ProjectFile`, `ProjectImage`, `Comment`, `Module`, `ProjectModule`, `ModuleQuestion`

**DTO pattern:** Each aggregate has multiple view-specific DTOs (e.g., `ProjectDescriptionDto`, `ProjectFilesDto`, `ProjectMembersDto`, `ProjectCommentsDto`). Role-based variants exist for `AccountDetailsDto` (`AdminAccountDetailsDto`, `EvaluatorAccountDetailsDto`, `MemberAccountDetailsDto`).

## Authentication & Security

Auth uses **AWS Cognito JWT** tokens (issuer: `https://cognito-idp.us-east-2.amazonaws.com/us-east-2_KgY5zciHq`).

- `CognitoJwtAuthenticationConverter` extracts the `cognito:groups` claim and maps groups to Spring `GrantedAuthority` (e.g., `ROLE_ALUMNO`, `ROLE_EVALUADOR`, `ROLE_ADMIN`).
- `CognitoJwtValidator` validates issuer and custom claims.
- `SecurityConfiguration` currently has `@Profile("!prod")` permitting all requests — production security is not yet configured.
- Method-level security is enabled (`@PreAuthorize`, `@Secured`, `@RolesAllowed` are available).

## Database

PostgreSQL. Schema in `sql/tables.sql`, seed data in `sql/seed.sql`.

**Roles:** `ROLE_ALUMNO`, `ROLE_ADMIN`, `ROLE_EVALUADOR`, `ROLE_USUARIO`

**Local dev config** (`src/main/resources/application.properties`):
```
spring.datasource.url=jdbc:postgresql://localhost:5432/proyectosmodulares
spring.datasource.username=postgres
```

Override via env vars: `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`.

## Known Incomplete Areas

Several service methods are stubs pending implementation:
- `ProjectService.addProjectMember` / `addProjectEvaluator`
- `AuthService.validateIdToken`
- `application-prod.properties` is empty — production configuration not yet implemented
