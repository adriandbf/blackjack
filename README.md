# Blackjack

A family-friendly, single-player Blackjack table played with play chips only (no money, no purchases), with a refill button when you run low. The server is authoritative: it owns the shoe, validates every action and never sends the dealer's hole card or the deck order to the browser before the round is settled.

## Run it

Requirements: Docker (with Docker Compose).

```bash
docker compose up --build
```

Then open http://localhost:8080.

- Backend API (dev only, bound to 127.0.0.1): http://localhost:8090
- Reset all data: `docker compose down -v`

## Tests

```bash
cd backend && ./mvnw test   # engine unit tests + API tests (API tests start Postgres via Testcontainers, so Docker must be running)
```

## Frontend dev server

```bash
docker compose up -d db backend
cd frontend && npm install && npm run dev   # proxies /api to localhost:8090
```
