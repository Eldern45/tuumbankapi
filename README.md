# Tuum Bank API

A core banking service implementing account and transaction management with event publishing.

Built with Java 21, Spring Boot 4.0.5, MyBatis, PostgreSQL 16, and RabbitMQ.

---

## Building and running

### Prerequisites

- Docker Desktop
- JDK 21 (if you want to build locally)

### Full Docker build

```bash
docker compose --profile prod up --build
```

The API is available at `http://localhost:8081`.

### Local development

```bash
./gradlew bootRun
```

The API is available at `http://localhost:8080`.

### Running tests

```bash
./gradlew test
```

Tests use Testcontainers - no running infrastructure required. JaCoCo coverage is enforced at ≥ 80% (current: **88%** instruction coverage across 23 tests).

---

## API

### Create account

```
POST /accounts
{
  "customerId": "<uuid>",
  "country": "EE",
  "currencies": ["EUR", "USD"]
}
```

Supported currencies: `EUR`, `SEK`, `GBP`, `USD`. Duplicate currencies in the request are silently deduplicated.

### Get account

```
GET /accounts/{accountId}
```

### Create transaction

```
POST /accounts/{accountId}/transactions
{
  "amount": "100.00",
  "currency": "EUR",
  "direction": "IN",
  "description": "salary"
}
```

`direction` is `IN` (credit) or `OUT` (debit). Amounts are stored with 2 decimal places (`NUMERIC(19,2)`) matching the precision of all supported currencies.

### List transactions

```
GET /accounts/{accountId}/transactions
```

---

## Key design decisions

### Pessimistic locking

Balance updates use `SELECT ... FOR UPDATE` before writing. The row lock is held for the duration of the transaction, ensuring that concurrent requests against the same account are serialised at the database level.

### Transactional event publishing

Events are published via `@TransactionalEventListener(phase = AFTER_COMMIT)`. This guarantees that RabbitMQ messages are only sent after the database transaction commits successfully. Publishing inside the transaction risks sending an event for a transaction that later rolls backa and publishing naively after the transaction risks the process dying between commit and publish. The after-commit listener eliminates both failure modes.

### Single queue, topic exchange

All events (`account.created`, `account.balance.updated`, `account.transaction.created`) are published to one topic exchange (`account.events`) and bound to one queue (`account.events.q`) via the wildcard `account.#`. This keeps the broker configuration simple for a single consumer. Splitting into per-event-type queues is a one-line binding change if independent consumers are needed later.

### Error response format

All errors return a consistent `ApiError` body with `status`, `error`, `message`, and `details` (field-level validation failures). Invalid enum values include the allowed values in the message (e.g. `"Invalid value 'BTC' for field 'currency' — allowed: [EUR, SEK, GBP, USD]"`), which is more useful to an API consumer than a generic parse error.

---

## Throughput estimate

**Development machine:** AMD Ryzen 5 7600X, 32 GB RAM, NVMe SSD, Windows 11  
**Stack:** Spring Boot 4 (virtual threads disabled — platform threads), Postgres 16 in Docker, single app instance

A `POST /accounts/{id}/transactions` request touches:
1. One `SELECT` (account existence check)
2. One `SELECT ... FOR UPDATE` (balance lock)
3. One `UPDATE` (balance)
4. One `INSERT` (transaction record)
5. One after-commit RabbitMQ publish (async, does not block the HTTP response)

Each request holds a DB connection and a row lock for the duration of steps 1–4. The bottleneck is connection pool throughput against the Postgres container.

With the default HikariCP pool size of 10 and Postgres in Docker on localhost, a realistic estimate on my machine is ~400–600 write transactions per second. If it was Linux, x2. Read-only `GET` endpoints are meaningfully faster since they hold no locks.

---

## Horizontal scaling

### Stateless application layer

The app is stateless. Adding instances behind a load balancer requires no application changes.

### Database

- **Connection pools** must be sized per instance. With `N` instances each holding a pool of 10, Postgres sees `10N` connections. Postgres struggles above a few hundred connections; a connection pooler like **PgBouncer** is necessary before scaling past ~5 instances.
- **The row-level `FOR UPDATE` lock** scales correctly under horizontal deployment. Concurrent requests from different app instances contend on the same DB row, and Postgres serialises them. No application-level distributed lock is needed.
- **Read replicas** can serve `GET /accounts` and `GET /accounts/{id}/transactions` by routing read-only transactions to a replica, which reduces load on the primary.



RabbitMQ is already external to the app, so multiple instances publish to the same exchange without coordination. If consumers are added later, competing consumers on the same queue provide natural load balancing.

---

## Usage of AI

To be honest, I hadn’t worked with message brokers or MyBatis before, so I used various articles and videos to learn the basics and relied on AI as a teaching assistant for these technologies. I’m also not ashamed to say that AI provided me with tremendous support throughout the entire project, suggesting syntax, explaining some of the finer points of SQL and Spring Boot, and helping me structure the project. Despite all this, I fully understand the project - otherwise, it wouldn’t make sense. I also believe that developers who aren’t using AI right now are falling far behind. Agents significantly boost productivity, which means deadlines are met faster, which only helps the business. However, of course, a developer must fully understand the technologies being used. Otherwise, there’s a risk that the AI agent will write potentially unsafe code. It’s first and foremost an assistant, not an oracle.