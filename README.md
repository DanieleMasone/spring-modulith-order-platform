# Spring Modulith Order Platform

[![CI](https://github.com/DanieleMasone/spring-modulith-order-platform/actions/workflows/ci.yml/badge.svg?branch=main&event=push)](https://github.com/DanieleMasone/spring-modulith-order-platform/actions/workflows/ci.yml)
[![Coverage](https://img.shields.io/badge/dynamic/xml?url=https%3A%2F%2Fdanielemasone.github.io%2Fspring-modulith-order-platform%2Fjacoco%2Fjacoco.xml&query=round%28%281000%20%2A%20number%28%2Freport%2Fcounter%5B%40type%3D%27LINE%27%5D%2F%40covered%29%29%20div%20%28number%28%2Freport%2Fcounter%5B%40type%3D%27LINE%27%5D%2F%40covered%29%20%2B%20number%28%2Freport%2Fcounter%5B%40type%3D%27LINE%27%5D%2F%40missed%29%29%29%20div%2010&label=coverage&suffix=%25&color=blue)](https://danielemasone.github.io/spring-modulith-order-platform/jacoco/)
[![License](https://img.shields.io/github/license/DanieleMasone/spring-modulith-order-platform)](LICENSE)

Production-oriented modular monolith for order management. The repository demonstrates modular design, contract-first APIs, domain events, architecture governance, reliable PostgreSQL persistence and automated documentation without adding distributed infrastructure that this use case does not need.

For local setup, API examples, architecture details and troubleshooting, see the [published User Guide](https://danielemasone.github.io/spring-modulith-order-platform/user-guide/).

## Architecture

The application is one Spring Boot 4 deployable governed by Spring Modulith.

```text
com.example.orderplatform

|-- customers
|-- pricing
|-- orders
|-- payments
`-- notifications
```

Each business module uses only the packages it needs from this pragmatic layout:

```text
module

|-- api
|-- application
|-- domain
`-- infrastructure
```

The `api` package is the public module surface. Spring Modulith `@NamedInterface("api")` annotations make those surfaces explicit, and module-level `@ApplicationModule(allowedDependencies = ...)` declarations keep dependencies intentional. `ApplicationModules.verify()` enforces inter-module dependencies, cycle freedom and named interface access. The Modulith discovery excludes generated OpenAPI packages.

The project follows a pragmatic ports-and-adapters style inside each Spring Modulith module: domain logic remains framework-independent, application services orchestrate use cases, and infrastructure adapters contain persistence and technical integrations. Outbound ports are introduced only where they keep Spring Data and JPA entities out of application services; the package layout remains `api`, `application`, `domain` and `infrastructure` instead of adding cosmetic `ports` or `adapters` folders.

## Module Collaboration

Orders uses synchronous module API dependencies where immediate consistency is required:

* `customers :: api` validates that a customer exists.
* `pricing :: api` quotes products before an order is accepted.

Downstream collaboration uses domain events:

* `OrderCreatedEvent` prepares a payment record and creates a customer notification.
* `PaymentAuthorizedEvent` creates an operational notification.

Spring Modulith's internal Event Publication Registry stores listener deliveries in PostgreSQL within the originating transaction. Synchronous post-commit listeners keep their own transactions; unfinished deliveries are retried once per application restart. Payment uniqueness and atomic notification deduplication make replay safe. Completed publications are deleted, so no cleanup scheduler, external broker or external outbox is required. See the User Guide for failure and recovery semantics.

JPA entities and repositories stay inside module `infrastructure` packages. Public module APIs expose records and interfaces, not persistence types.

## OpenAPI First

The source contract is:

```text
src/main/resources/openapi/order-platform-api.json
```

Maven generates Java interfaces and DTOs during `generate-sources`. Controllers implement the generated interfaces and map requests to module use cases. Generated Java sources are not committed.

After `./mvnw clean verify`, Maven also generates:

```text
target/generated-docs/openapi/index.html
target/generated-docs/openapi/openapi.json
```

## Persistence

The application uses PostgreSQL, Spring Data JPA and Flyway. PostgreSQL is also used in integration tests through Testcontainers. Hibernate validates the schema and does not generate it.

```text
src/main/resources/db/migration
|-- V1__initial_schema.sql
|-- V2__seed_price_catalog.sql
`-- V3__event_publication_registry.sql
```

The seed data is limited to the reference price catalog required for realistic order and pricing flows.

## API Surface

The main workflow endpoints are:

```text
POST /customers
POST /pricing/quote
POST /orders
POST /payments/authorize
GET  /notifications
```

The contract also exposes read endpoints for customer, order and payment lookup. Validation, not-found, conflict and business-rule failures are returned as RFC7807 `ProblemDetail` responses.

See the [User Guide](https://danielemasone.github.io/spring-modulith-order-platform/user-guide/) for practical cURL examples.

## Testing Strategy

The build includes:

* Domain unit tests for customer registration, pricing rules, order creation, payment authorization and notification drafts.
* Application tests for use case orchestration, duplicate-customer conflicts and module API behavior.
* Spring Boot integration tests with Testcontainers and PostgreSQL for REST happy paths, validation failures, not-found failures, business-rule failures, persistence and event consumption.
* PostgreSQL fault-injection tests for durable publications, rollback, restart recovery and duplicate event safety.
* Spring Modulith verification of module boundaries and Enterprise Architecture Rules checks of internal package boundaries.
* Maven artifact checks for JaCoCo, Javadoc, OpenAPI documentation and the GitHub Pages artifact.

The project intentionally has no H2 dependency.

Enterprise Architecture Rules 1.0.0 is a Maven test dependency that complements Spring Modulith with policies evaluated by ArchUnit against compiled production classes, including generated OpenAPI types. All five modules require application and infrastructure classes. Customers, orders, payments and notifications also require domain classes. Pricing has no domain package today, and the wildcard covers it if one is added. [Maven Central](https://central.sonatype.com/artifact/io.github.danielemasone/enterprise-architecture-rules/1.0.0) · [Versioned release](https://github.com/DanieleMasone/enterprise-architecture-rules/releases/tag/v1.0.0)

Domain packages cannot depend on Spring (including Spring Data), Jakarta Persistence, Hibernate, generated OpenAPI types or application and infrastructure packages. Application packages cannot depend on infrastructure, so infrastructure adapters implement application-owned outbound ports. Maintainers review upgrades manually and verify that the resolved ArchUnit version remains compatible with both libraries and preserves the application runtime dependency graph.

## Generated Documentation

Maven is the single assembly path. Running `./mvnw clean verify` copies the maintained landing page, HTML User Guide and shared site assets, generates the reports and assembles the Pages artifact:

* [GitHub Pages landing page](https://danielemasone.github.io/spring-modulith-order-platform/)
* [User Guide](https://danielemasone.github.io/spring-modulith-order-platform/user-guide/)
* [OpenAPI documentation](https://danielemasone.github.io/spring-modulith-order-platform/openapi/)
* [OpenAPI JSON](https://danielemasone.github.io/spring-modulith-order-platform/openapi/openapi.json)
* [Javadoc](https://danielemasone.github.io/spring-modulith-order-platform/javadoc/)
* [JaCoCo coverage](https://danielemasone.github.io/spring-modulith-order-platform/jacoco/)

The maintained site sources are `src/site/index.html`, `src/site/user-guide/index.html` and `src/site/assets/`. GitHub Pages publishes only `target/pages`; generated reports, copied site output and generated OpenAPI sources are not committed.

## Local Development

Quick start:

```bash
docker compose up -d
./mvnw clean verify
./mvnw spring-boot:run
```

The [published User Guide](https://danielemasone.github.io/spring-modulith-order-platform/user-guide/) contains the full local workflow, sample requests and troubleshooting notes. Maven copies its maintained HTML source into the Pages artifact.

The operational `GET /actuator/health` endpoint reports only overall status, including PostgreSQL connectivity. All other management endpoints remain unexposed; health is separate from the business OpenAPI contract.

## Docker Usage

Build verification should happen before image creation:

```bash
./mvnw clean verify
docker build -t spring-modulith-order-platform:local .
```

The Dockerfile packages the already-built jar and does not run tests again.

## CI/CD

The CI workflow uses Java 21 with Maven cache, runs one Maven `clean verify`, validates generated artifacts and Docker Compose, and builds the Docker image after tests pass. Only push or manual runs on `main` upload `target/pages` and deploy through the `github-pages` environment. Pull request builds have no Pages deployment permissions.

The separate CodeQL workflow scans Java, including generated OpenAPI sources. See [Testing and quality](https://danielemasone.github.io/spring-modulith-order-platform/user-guide/#testing-quality) for triggers, results and troubleshooting.

## Excluded Technologies

The repository intentionally excludes Kubernetes, microservices, Redis, Kafka, OAuth2, CQRS frameworks, external transactional outbox infrastructure, Arquillian and schema registry. Spring Modulith's internal Event Publication Registry only recovers in-process listener deliveries using the existing database.

## Design Trade-Offs

* The service favors a modular monolith over microservices so module boundaries can be demonstrated without network hops, distributed transactions or deployment sprawl.
* Domain events are used for post-commit payment and notification workflows, while customer validation and pricing stay synchronous because the order cannot be accepted without them.
* OpenAPI-first generation is limited to REST contracts. Internal module APIs remain hand-written records and interfaces so generated DTOs do not leak into the domain model.
* PostgreSQL and Flyway are used in both runtime and integration tests to keep schema behavior realistic. H2 is deliberately excluded.
* The project does not include an external outbox, external broker or production notification adapters. The current notification module records notification intents inside the monolith, with at-least-once internal delivery and domain-specific duplicate protection.

## License

Released under the MIT License. See [LICENSE](LICENSE).

Copyright (c) 2026 Daniele Masone.
