# AGENTS.md

## Project Goal

Build and maintain a production-oriented modular monolith order management platform suitable for senior backend and architecture interviews. The repository should demonstrate disciplined engineering choices, not tutorial code or artificial enterprise complexity.

## Architecture Principles

* The application is a single Spring Boot 4 deployable governed by Spring Modulith.
* Business modules are direct packages below `com.example.orderplatform`: `customers`, `pricing`, `orders`, `payments`, `notifications`.
* Each module may use `api`, `application`, `domain` and `infrastructure` packages. Do not add layers unless they remove real complexity.
* Use a pragmatic ports-and-adapters style inside those packages: domain logic remains framework-independent, application services orchestrate use cases, and infrastructure adapters contain persistence and technical integrations.
* Introduce outbound ports only for meaningful technical boundaries, such as keeping Spring Data repositories and JPA entities out of application services. Do not add cosmetic `ports` or `adapters` package trees.
* Cross-module references must go through named API interfaces or domain events.
* Module dependency rules live in module-level `package-info.java` files and must remain enforceable by `ApplicationModules.verify()`.
* Domain events are used for meaningful collaboration after state changes. Do not create decorative event chains.
* Spring Modulith's JDBC Event Publication Registry persists internal listener deliveries in the existing PostgreSQL database. Flyway owns its v2 schema; automatic schema initialization stays disabled.
* Keep domain-event listeners synchronous, `AFTER_COMMIT` and `REQUIRES_NEW`. Preserve their explicit listener IDs and serialized event contracts while outstanding publications exist. Do not replace them with asynchronous `@ApplicationModuleListener` without a consistency requirement.
* Recovery is one resubmission pass per application restart, without a retry scheduler. Delete successful publications. Payment order uniqueness and notification `(source_id, type)` uniqueness must protect replay; notification insertion must remain atomic.

## Generated Files Policy

Do not commit generated files from:

* `target/`
* `target/generated-sources/openapi/`
* `target/generated-docs/openapi/`
* `target/site/jacoco/`
* `target/pages/`

Generated OpenAPI interfaces and DTOs must come from the contract in `src/main/resources/openapi`.

## Documentation Generation Policy

Maven is the source of truth. `./mvnw clean verify` must generate:

* `target/site/jacoco/`
* `target/site/apidocs/`
* `target/generated-docs/openapi/index.html`
* `target/generated-docs/openapi/openapi.json`
* `target/pages/`
* `target/pages/user-guide/index.html`

Maintain `src/site/index.html` as the landing page and `src/site/user-guide/index.html` as the single User Guide source. Shared visual and interaction assets live under `src/site/assets/`. Maven copies those maintained static sources into `target/pages/`, including the User Guide under `target/pages/user-guide/`.

Do not maintain a duplicate Markdown User Guide or a second HTML copy. The HTML under `src/site` is source; the copied HTML, OpenAPI HTML, Javadoc and JaCoCo reports under `target` are generated build artifacts and must not be committed.

The landing page and User Guide must share the design assets, remain usable from 320px upward, support keyboard navigation and visible focus, persist light/dark theme selection, and avoid page-level horizontal overflow. Keep all internal Pages links relative so they work under the `/spring-modulith-order-platform/` project path. When documentation links or source paths change, verify every required Pages entry point during Maven `verify` and in the CI artifact check.

## Testing Policy

Keep management web exposure limited to Actuator health with no public component details. Use Boot's auto-configured DataSource health; keep management endpoints out of the business OpenAPI contract.

* Unit tests cover business rules and value objects.
* Integration tests use Testcontainers with PostgreSQL.
* Do not add H2.
* Architecture tests must fail the build when module boundaries are violated. Spring Modulith owns inter-module dependencies, cycles and named interface access through `ApplicationModules.verify()`. Keep generated OpenAPI packages excluded from Modulith discovery.
* Use Enterprise Architecture Rules 1.0.0 at Maven test scope for complementary internal policies. ArchUnit checks compiled production classes, including generated OpenAPI types. Require application and infrastructure classes in each business module and domain classes in customers, orders, payments and notifications. Pricing only needs a domain package if its business logic warrants one. Keep the wildcard coverage for future packages.
* Keep domain classes independent of Spring (including Spring Data), Jakarta Persistence, Hibernate, generated OpenAPI types, and application and infrastructure packages. Keep application classes independent of infrastructure while allowing adapters to implement application-owned ports.
* Keep tests focused on behavior and architectural risk.
* Verify durable delivery with PostgreSQL fault injection, independent application contexts on the same database, transaction rollback and duplicate event processing.

## CI/CD Policy

The CI workflow must:

* Run a single Maven `clean verify`.
* Verify generated artifacts.
* Validate Docker Compose.
* Build the Docker image after tests pass.
* Publish only `target/pages`, including shared site assets, the User Guide under `target/pages/user-guide/` and Javadoc under `target/pages/javadoc/`, to GitHub Pages.

Avoid duplicate Maven executions and unnecessary matrix builds.

Keep Pages write and OIDC permissions on the deploy job only. Upload Pages artifacts only from deployable runs on `main`; validation-only runs must not share the Pages concurrency group. Do not persist checkout credentials.

Use the dedicated CodeQL Advanced Setup on pushes and pull requests to `main` and on manual dispatch, with Default Setup disabled. Use a compile-only Maven Wrapper build in manual mode so CodeQL sees the generated OpenAPI interfaces and DTOs. Do not rerun integration tests or add a schedule.

## Dependency Maintenance Policy

* Dependency and tooling reviews must be initiated manually by the repository maintainer.
* Never add Dependabot, Renovate, cron jobs, scheduled dependency checks, update bots, scheduled maintenance workflows or automatic update pull requests.
* Adopt stable upgrades only when justified, preserve Spring Boot dependency management and validate retained upgrades with the existing quality gates.
* The test-scoped Enterprise Architecture Rules 1.0.0 dependency intentionally excludes its transitive ArchUnit 1.5.1 so Maven retains Spring Modulith's ArchUnit 1.4.2 at runtime and in tests. Compatibility was verified for this repository's use of the library through focused architecture tests and a full `./mvnw -B -ntp clean verify` with PostgreSQL integration tests.
* Review Enterprise Architecture Rules upgrades manually. Check ArchUnit compatibility with Spring Modulith and compare the resolved runtime graph before and after the change.

## Excluded Technologies

Do not introduce Kubernetes, microservices, Redis, Kafka, OAuth2, CQRS frameworks, external transactional outbox/event externalization infrastructure, Arquillian or schema registry unless the project goals are explicitly changed. The internal Spring Modulith Event Publication Registry is permitted solely for reliable in-process module event delivery.

## Coding Conventions

* Use Java 21 language features conservatively.
* Prefer records for immutable API and domain snapshots.
* Keep JPA entities inside module `infrastructure` packages.
* Use RFC7807 `ProblemDetail` for REST errors.
* Use constructor injection.
* Keep public types in module API packages intentionally small.
* Do not duplicate generated DTOs manually.

## Versioned Tooling

Keep the Maven Wrapper scripts (`mvnw`, `mvnw.cmd`) and
`.mvn/wrapper/maven-wrapper.properties` versioned.

Use Maven 3.10.2 with the `only-script` wrapper distribution.
The wrapper JAR is not required and must not be committed.

Local and CI builds must use `./mvnw clean verify`.
