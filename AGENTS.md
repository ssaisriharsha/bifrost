# Repository Guidance

## Branch Safety

- Before every file change, run `git branch --show-current` and verify the active branch.
- Agent changes must be made only on the `ai` branch. If the branch is `main`, do not edit and ask the user whether they explicitly authorize proceeding there. On any other branch, do not edit; ask the user to switch to `ai`.

## Project Overview

- This is a Java 25, Spring Boot 4.1.2 application using Spring MVC and Spring Cloud Gateway Server MVC. The Maven coordinates are `io.ssaisriharsha:bifrost`; Java sources use the package `io.ssaisriharsha.bifrost`.
- `BifrostApplication` configures Redis, the Spring Security chains, gateway routes, and conditional Redis Lua scripts.
- `filters/` contains JWT and rate-limiting filters; `utils/` contains JWT validation and public-key loading; `rate_limiters/` contains fixed-window, sliding-window log/counter, and token-bucket implementations.
- `src/main/resources/` contains the Spring YAML configuration and Lua scripts used by the rate limiters. `src/test/java/` currently contains a Spring context-load test.
- Gateway route behavior is configured in `BifrostApplication`; the current `/chatapp/hello` and `/test/login` mappings are temporary test wiring used to exercise login/signup flows, not a finalized public API design.

## Build and Test

- Use the Maven wrapper: `./mvnw test` to run tests, `./mvnw package` to build, and `./mvnw spring-boot:run` to launch the application.
- The project targets Java 25. Follow the existing Java formatting and package structure when changing code.
- The application uses Redis for JWT session-version checks and rate limiting. The active `dev` profile enables the sliding-window-counter limiter by default.
- JWT public-key settings are in `src/main/resources/application-dev.yaml`. The configured key path points to a local PEM file; PEM files are ignored by Git, so do not assume the key is present in a checkout or commit key material.

## Change Guidance

- Keep changes focused and preserve existing Spring MVC, security, and Redis integration patterns.
- When changing rate-limiter behavior, review both its Java implementation and the corresponding Lua script in `src/main/resources/`.
- Add or update tests for behavioral changes; the existing context-load test alone does not cover gateway, JWT, or rate-limiter behavior.

## Ecosystem and Architecture

- Bifrost is intended to be the sole externally accessible gateway in a backend ecosystem: Heimdall owns identity and token lifecycle, Flash is a downstream chat service, and Brook is a planned downstream music service.
- Bifrost, Heimdall, and ChatApp are incomplete, infrastructure-first projects. ChatApp is currently a stub rather than a feature-complete application; distinguish scaffolding and experiments from delivered product behavior, and verify current code before treating roadmap items as implemented or promised.
- Heimdall's security foundation was developed from ChatApp's security framework, with authentication extracted and subsequently updated. ChatApp's independent authentication code is legacy scaffolding planned for migration to gateway-provided header authentication; do not mistake it for the intended final token-ownership model.
- Preserve the servlet-based architecture: use Spring Cloud Gateway MVC with Spring MVC/Tomcat. Do not migrate to Gateway WebFlux/Netty or introduce reactive programming without a demonstrated requirement and explicit discussion.
- Keep gateway concerns—routing, token validation, trusted identity propagation, rate limiting, and request/header handling—separate from downstream business logic and authorization.
- Current local routes and the shared development port are known test setup choices; they need redesign/separation for the intended multi-service runtime, but are not surprising defects. Before running services together, verify and configure distinct ports/upstream locations.
- Prefer service-level or path-family routes where they fit rather than duplicating a gateway route for every downstream controller endpoint. Eureka can register/discover service instances, but it does not choose the public API path structure or remove the need for route/path-rewrite decisions; verify Gateway MVC support against the project's actual Spring Cloud versions before proposing discovery-based routing.
- PostgreSQL is the preferred relational store when persistence is needed; Redis is used for distributed state and caching; Docker is the deployment direction. Verify current project configuration before assuming any of these are fully deployed or configured.
- Java 21 virtual threads have been considered as a servlet concurrency option; do not assume they are enabled or add them without checking the current runtime and configuration.

## Authentication and Identity Boundaries

- Heimdall exclusively owns access/refresh-token issuance, refresh-token rotation, persistence, and revocation lifecycle. Bifrost validates access tokens but must not issue or manage refresh tokens.
- Cookie-based JWT authentication is the current default; do not introduce bearer-token support unless asked. The current authority-free authenticated principal is intentional for now; verify actual code and requirements before treating absent authorities as a defect.
- `LoginJwtChecker` is intended to short-circuit the login endpoint when the request already has a valid JWT. Do not call this behavior broken based on a static-code concern alone; establish the intended flow and reproduce an actual failure first.
- The intended access-token design uses RS256 and claims including issuer (`iss`), audience (`aud`), session ID (`sid`), version (`ver`), and expiration. Verify actual validators and configuration before relying on any particular claim or algorithm.
- Bifrost's gateway role includes validating the access token and checking shared Redis session-version/revocation state as currently implemented; inspect the validator and its failure behavior before changing or claiming coverage. Audience authorization is delegated to the downstream service, which checks the trusted `x-aud` value and decides whether the request is allowed.
- Downstream services own application-specific authorization. Bifrost establishes the trusted identity boundary and supplies trusted identity/audience context; it should not absorb every downstream service's business authorization rules.
- `Secure=false` on cookies is a known local-HTTP development setting, not a production recommendation. Keep deployment settings appropriate to the actual transport (including `Secure=true` for browser cookies over HTTPS); cookie-authenticated state-changing browser requests still require an intentional CSRF decision.
- Mutual TLS between internal services is a future hardening direction unless the repository demonstrates it is already implemented. Do not describe it as active based only on this guidance.

## Trusted Headers and Servlet Request Handling

- Never trust client-supplied identity or audience headers. Remove incoming `X-Bifrost-*` and `x-aud` values case-insensitively, then set the trusted identity headers (where used) and `x-aud` from validated token claims or trusted route configuration, as appropriate to the flow. In particular, do not forward a client-provided `x-aud` as if it were gateway-verified.
- Keep client-header removal and gateway-header injection as distinct operations. For authenticated downstream requests, preserve the order: sanitize headers, validate the token, derive trusted values, inject them, apply rate limiting, then route. For unauthenticated login/signup flows, use an explicitly trusted route/service audience rather than accepting the client's audience header.
- When changing servlet request wrappers, ensure the wrapped request is passed down the filter chain. Keep `getHeader()`, `getHeaders()`, and `getHeaderNames()` consistent so hidden headers cannot reappear through enumeration APIs.
- A wrapper created inside a filter is not automatically a Spring bean and does not replace separately injected `HttpServletRequest` instances; check the actual chain and consumers before relying on wrapper behavior.
- Downstream header-based Spring Security integration is planned: services should validate required gateway identity data, establish an authentication object and `SecurityContext`, and apply method-level authorization where appropriate. Treat this as future integration context, not proof it is already implemented.

## Rate-Limiting Engineering

- Rate limiting is intended to use Redis-backed distributed state, servlet filters, conditional activation, and atomic Lua operations. Inspect the active configuration and both Java and Lua implementations before changing behavior; explored algorithms are not necessarily production-ready.
- Evaluate atomicity under concurrency, expiration boundaries, sliding-log memory growth, key design and client identification, Redis outages/fallback behavior, HTTP 429 responses, and filter ordering.
- Preserve the existing Redis and servlet integration patterns, and add tests for behavior changes that cover relevant boundary and failure cases—not only the Spring context load.

## Roadmap and Agent Workflow

- Treat Redis session caching/revocation improvements, Heimdall fallback strategies, Redis failure handling, production-grade rate limiting, observability, mTLS, Docker orchestration, and additional downstream services as roadmap items unless current code/configuration proves otherwise.
- Infrastructure is being built before application features. Prioritize a correct working infrastructure path without prematurely expanding resilience or production-hardening scope; identify those items as follow-up work unless the specific task requires them.
- Before implementation, inspect the relevant routes, filters, security configuration, Redis scripts, dependencies, and tests; identify what already exists and avoid duplicating it.
- For material architectural choices, explain alternatives and trade-offs before choosing. Prefer focused changes, standard Spring/Java mechanisms, and no new dependencies without a clear need.
- Consider concurrency and failure scenarios, run the narrowest meaningful tests, review the final diff, and report any remaining limitations. Passing tests alone is not sufficient evidence that a security-sensitive behavior is correct.