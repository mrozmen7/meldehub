# ADR 0010 — Containerized PostgreSQL and Kafka for integration verification

- **Status:** Accepted
- **Date:** 2026-08-10

## Context

The integration profile previously used an H2 in-memory database with Flyway disabled and
`@EmbeddedKafka`. This kept tests fast, but it did not verify PostgreSQL migrations, PostgreSQL
dialect behaviour, or the networked Kafka client configuration used by the application. A fallback
to `localhost:9092` also made test results depend on a developer machine.

## Decision

Integration tests use shared PostgreSQL 16 and Kafka Testcontainers for the lifetime of the Maven
test JVM. Spring receives their connection values through `@DynamicPropertySource`. Flyway creates
the real schema and rebuilds it before each test method. Kafka verification consumers use generated
consumer-group IDs and the container bootstrap address; no embedded broker or localhost fallback
remains.

## Consequences

- (+) CI verifies migrations, persistence semantics, serialization, producer/broker/consumer wiring
  and the transactional outbox against the same infrastructure families as local Docker Compose.
- (+) Tests no longer rely on a locally running Kafka broker or data left by a previous test.
- (-) Docker is now a required test runtime and the suite has container startup cost.
- (-) These tests prove infrastructure integration, not cloud operations, high availability, or a
  production security certification.

## Alternatives

- Keep H2 and `@EmbeddedKafka` — rejected because they can produce false confidence across database
  dialect and broker-runtime boundaries.
- Use a shared external test database/broker — rejected because it creates mutable shared state and
  makes local and CI execution environment-dependent.
