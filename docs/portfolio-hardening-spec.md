# MeldeHub Portfolio Hardening — Specification

## Goal

Make MeldeHub an honest, reviewable secondary technical reference for a Java / Spring Boot /
Angular application. The work strengthens production-relevant verification and presentation; it
does not add unrelated product features.

## Scope

1. Replace the H2-backed integration-test profile with PostgreSQL Testcontainers and run Flyway
   migrations in tests.
2. Replace embedded Kafka tests with an isolated Kafka Testcontainer shared by integration tests.
3. Keep the transactional-outbox and idempotency assertions, now against real infrastructure.
4. Add a short German and English portfolio summary at the top of the README, make the case-routing
   product the primary story, and move Engineering Graph / agentic process material to a secondary
   section.
5. Present the reviewer-facing Angular UI in English and add screenshots captured from the running
   application to the README. They are illustrative UI evidence, not claims of a live customer
   deployment.

## Acceptance criteria

- No H2 dependency or H2 test datasource remains.
- Integration tests use PostgreSQL and Kafka containers with no `localhost:9092` fallback.
- Flyway migrations run during integration tests.
- `mvn clean verify` passes with the coverage gate.
- README gives a reviewer an understandable product, architecture, verification and scope summary
  in German and English before the agentic-engineering material.
- README screenshots are checked into the repository and correspond to the actual Angular UI.
- An evidence record states the verification results and memory impact.

## Deliberately excluded

- A cloud deployment, customer integration, SSO, or a production security certification.
- New agentic product behaviour. AI/agentic material remains documentation about the engineering
  process, not a claim about the municipal case-routing product.
