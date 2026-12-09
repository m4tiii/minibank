# Minibank

## Description

Minibank is a REST API for a simple bank that handles transfers between accounts. It is designed for safe concurrent transfers: accounts are locked with pessimistic locks in ascending ID order, which prevents deadlocks when transfers A → B and B → A run at the same time.

I built this project as a portfolio piece to learn Spring Boot, transaction handling and concurrency.


## Tech stack

 - Java 25, Spring Boot 4.1.2
 - PostgreSQL 18
 - Flyway
 - JUnit 6, Mockito, Testcontainers
 - Maven, Docker

## Requirements

- JDK 25 or newer
- Docker Desktop (running)

## Getting Started

1. Clone the repository:

```
git clone https://github.com/m4tiii/minibank.git
cd minibank
```

2. Start the database:

```
docker compose up -d
```

3. Build and run tests:

```
./mvnw verify
```

4. Run the application:

```
./mvnw spring-boot:run

```

The database runs on `localhost:5440` (user: `minibank`, password: `minibank`).
Tables are created automatically by Flyway on startup.

## Running tests
e
```
./mvnw verify
```

Tests uses Testcontainers, so docker must be running.

## API Endpoints

| Method | Path | Description |
|---|---|---|
| POST | `/accounts` | Create a new account |
| GET | `/accounts/{id}` | Get account details by ID |
| POST | `/accounts/{id}/deposits` | Deposit money into an account |
| POST | `/accounts/{id}/withdrawals` | Withdraw money from an account |
| POST | `/transfers` | Transfer money between accounts (requires `Idempotency-Key` header) |

## Known issues

Known bugs and planned improvements are tracked in [GitHub Issues](https://github.com/m4tiii/minibank/issues).


