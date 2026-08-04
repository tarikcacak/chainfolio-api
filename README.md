# Chainfolio API

A Spring Boot REST API that tracks ETH and ERC-20 token balances for any Ethereum wallet. On-chain data comes from [Alchemy](https://www.alchemy.com); balances are captured as point-in-time snapshots in PostgreSQL so reads never have to hit the blockchain.

## Features

- **Wallet lookup** — reads the latest cached snapshot for a wallet (no blockchain call)
- **On-demand refresh** — forces a fresh sync: live ETH balance + automatic ERC-20 token discovery via Alchemy's enhanced APIs (no need to know in advance which tokens a wallet holds)
- **History** — every past snapshot for a wallet, newest first
- **Spam filtering** — tokens with a bogus supply/decimals (common with scam contracts) or implausibly long symbols are filtered out before they ever reach the database
- **Health check** — independent liveness of Alchemy and the database
- **Interactive API docs** — Swagger UI, generated from the actual code
- **One-command startup** — the whole stack (API + Postgres + pgAdmin) runs via Docker Compose

## Tech stack

| | |
|---|---|
| Language / runtime | Java 21, Spring Boot 4.1 |
| Persistence | PostgreSQL, Spring Data JPA, Flyway migrations |
| Blockchain | [Web3j](https://github.com/web3j/web3j) + Alchemy (JSON-RPC and enhanced APIs) |
| API docs | springdoc-openapi (Swagger UI) |
| Testing | JUnit 5, Mockito, AssertJ, Testcontainers |
| Containerization | Docker, Docker Compose |

## Architecture

```mermaid
flowchart TD
    Client(["Client"]) -->|HTTP| Controllers

    subgraph Controllers["Controllers"]
        PC["PortfolioController"]
        WC["WalletController"]
        HC["HealthController"]
    end

    PC --> PS["PortfolioService<br/>(orchestration)"]
    WC --> WS["WalletService"]
    HC --> HS["HealthService"]

    PS --> TS["TokenService<br/>(normalize + spam filter + pricing)"]
    PS --> SS["SnapshotService<br/>(persistence only)"]
    PS -->|"validate + ETH balance"| BC
    HS -->|"latest block"| BC

    TS --> BC["BlockchainClient"]
    TS --> PR["PricingClient"]

    SS --> Repos[("Repositories")]
    WS --> Repos
    PS --> Repos

    BC -->|"JSON-RPC +<br/>enhanced APIs"| Web3j["Web3j"]
    Web3j --> Alchemy[("Alchemy")]
    PR -->|"Prices API<br/>(REST)"| Alchemy

    Repos --> Postgres[("PostgreSQL")]
```

Each layer has one job: controllers only handle HTTP, `PortfolioService` only orchestrates, `TokenService` only normalizes chain data into clean DTOs (and merges in USD prices), `SnapshotService` only persists, and `BlockchainClient`/`PricingClient` are the only classes that ever talk to Alchemy — one over JSON-RPC via Web3j, the other over its separate REST Prices API.

### Data model

```
wallet (id, address, created_at)
  └── portfolio_snapshot (id, wallet_id, eth_balance, total_usd, created_at)
        └── token_balance (id, snapshot_id, symbol, contract, balance, price_usd, value_usd)
```

`portfolio_snapshot` and `token_balance` cascade-delete with their parent.

## Installation

### Option 1 — Docker Compose (recommended)

Brings up the API, PostgreSQL, and pgAdmin together with one command.

```bash
cp .env.example .env   # then fill in ALCHEMY_API_KEY — get a free key at alchemy.com
docker compose up
```

- API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html
- pgAdmin: http://localhost:5050

### Option 2 — Local development

Run Postgres/pgAdmin in Docker but the API directly via Gradle (faster iteration, hot reload via DevTools):

```bash
cp .env.example .env
docker compose up postgres pgadmin -d
./gradlew bootRun
```

### Running tests

```bash
./gradlew test
```

Requires Docker — repository and integration tests spin up a real, throwaway PostgreSQL via [Testcontainers](https://testcontainers.com). No `.env` or Alchemy credentials needed; the blockchain client is mocked in tests.

### Environment variables

| Variable | Purpose |
|---|---|
| `POSTGRES_DB` / `POSTGRES_USER` / `POSTGRES_PASSWORD` | Database credentials |
| `ALCHEMY_API_KEY` | Alchemy API key (required) |
| `ALCHEMY_NETWORK` | Alchemy network, e.g. `eth-mainnet` |
| `PGADMIN_DEFAULT_EMAIL` / `PGADMIN_DEFAULT_PASSWORD` | pgAdmin login |

## API overview

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/v1/portfolio/{wallet}` | Latest cached portfolio |
| `GET` | `/api/v1/portfolio/{wallet}/history` | All past snapshots, newest first |
| `POST` | `/api/v1/portfolio/{wallet}/refresh` | Force a new blockchain sync |
| `GET` | `/api/v1/wallets` | 20 most recently seen wallets |
| `GET` | `/health` | Alchemy + database status |

Full interactive documentation, generated from the code, is at `/swagger-ui.html`; the raw OpenAPI spec is at `/v3/api-docs`.

## Roadmap

Built so far:

- [x] Project scaffold, Postgres, Docker Compose for local dev
- [x] `wallet` / `portfolio_snapshot` / `token_balance` schema with Flyway migrations
- [x] Blockchain layer — ETH balance, automatic ERC-20 discovery, transaction history, address validation
- [x] Portfolio orchestration, token normalization, and snapshot persistence as separate services
- [x] REST API — lookup, history, refresh, recent wallets, health
- [x] Centralized exception handling with typed error codes
- [x] Full test suite — controller, service, repository, and integration tests with Testcontainers
- [x] Full containerization via Docker Compose
- [x] API documentation (this README, Swagger)
- [x] USD pricing — `priceUsd` / `valueUsd` (via Alchemy's Prices API, batched) and `totalUsd`

## Screenshots

Interactive Swagger UI, generated from the live API:

![Swagger UI overview](docs/screenshots/swagger-overview.jpg)

A live `GET /api/v1/portfolio/{wallet}` call executed from Swagger UI against a real wallet:

![Live API response in Swagger UI](docs/screenshots/swagger-live-response.jpg)
