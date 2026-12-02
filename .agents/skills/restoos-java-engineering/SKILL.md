---
name: restoos-java-engineering
description: Enforce RestoOS Java 21, Spring Boot 3.5.x Modular Monolith boundaries, OOAD invariants, and package rules.
---

# RestoOS Java Engineering

## When to Use
Activate when creating or modifying any Java class, Spring configuration, controller, service, entity, or DTO.

## Mandatory Rules
- **Stack:** Java 21 LTS, Spring Boot 3.5.x, Spring MVC, Spring Data JPA/Hibernate, Maven Wrapper (`mvnw`). No React/Vue/Angular SPA.
- **Modular Monolith:** Follow `DOC/02-TECHNICAL-ARCHITECTURE/04-JAVA-MODULE-AND-PACKAGE-ARCHITECTURE.md` (`com.restoos.<module>.{domain,repository,service,web,event}`). Maintain acyclic dependencies.
- **Boundaries:** Keep controllers thin (DTO binding, `@Valid`, security guards, single service call). Never put `BigDecimal` bill math, Razorpay HMAC verification, or state-machine transitions in controllers or Thymeleaf templates.
- **Domain & Money:** Use `BigDecimal` (`scale = 2`) for all monetary values; enforce domain invariants inside entities/aggregates (`05-DOMAIN-MODEL-AND-OOAD-DESIGN.md`).
- **Verification:** Run `./mvnw test` after changes.

