# Blackjack

A polished, family-friendly, single-player Blackjack table played with **play chips only**: no money, no purchases, and a refill button whenever you run low.

**Why a hidden-information game:** the interesting problem is the same one Chess.com has with fair play. The server is authoritative: it owns the shuffled shoe, validates every action, and never sends hidden information to the browser. The dealer's hole card and the deck order stay on the server until the round is settled, and the shuffle seed is never sent at all. The client can't cheat by reading responses, and it is never trusted to say what happened.

![Blackjack table](docs/screenshot.png)

## Run it

Requirements: Docker with Docker Compose.

```bash
make up            # or: docker compose up --build
```

Open **http://localhost:8080**. Stop with `make down`; reset all data with `docker compose down -v`.

### Kubernetes (kind)

Requirements: Docker, [kind](https://kind.sigs.k8s.io/) and kubectl.

```bash
make k8s           # creates the kind cluster if needed, builds and loads images, applies k8s/, waits for rollout
```

The first `make k8s` on a clean machine takes several minutes while the images build. Open **http://localhost:8081**. Remove the cluster with `make k8s-down`.

## Features

- 6-deck shoe, freshly shuffled every round; dealer stands on all 17s; blackjack pays 3:2.
- Hit, Stand and Double (first two cards, if your chips cover a second bet).
- Bets of 10–500 in multiples of 10, so 3:2 payouts are always whole chips.
- Starts with 1,000 chips; **Refill to 1,000** when you can't cover the minimum bet and no round is in progress.
- Hole-card flip on reveal, live totals ("Soft 18", "Showing 9"), result banner with the chip change, stats (hands, win rate).
- Resumes the round in progress after a refresh; a stale player id (e.g. after a database reset) quietly gets a new player.
- Two tabs or double-clicks can't corrupt a game: stale actions get a 409 and the UI refreshes.
- Accessible: card labels ("Ace of spades"), results announced with `aria-live`, respects `prefers-reduced-motion`, works down to ~360px.

## Architecture

```
Browser (React)
   │  fetch /api/...
   ▼
nginx (frontend container) ──/api──▶ Spring Boot API (stateless, 2 replicas on k8s)
                                         │  controller → service → engine (pure Java)
                                         ▼
                                     PostgreSQL
```

| Layer | Stack |
|---|---|
| Backend | Java 21, Spring Boot 4.1 (Web MVC, Data JPA, Validation, Actuator), Maven |
| Database | PostgreSQL 16, Flyway |
| Frontend | React 19, Vite, TypeScript, CSS modules; cards drawn in CSS |
| Serving | nginx serves the frontend and proxies `/api` (prefix stripped) to the backend |
| Infra | Docker Compose; Kubernetes manifests + kind |

- **`engine`** is pure Java with no Spring and no I/O (enforced by a test): cards, seeded shoe, hands, dealer policy, payouts and the round state machine.
- **Rounds are stored as seed + actions** and rebuilt by replay on every request. Storage is tiny, tests are deterministic, and history comes for free. A `rules_version` column guards replays against future rule changes.
- **One mapper** (`api/RoundMapper`) decides what the client sees. Until a round settles, the dealer shows the upcard plus `{"hidden": true}`.
- **Consistency:** an explicit `expectedVersion` check for stale clients, JPA `@Version` for racing requests, a `(round_id, seq)` primary key against duplicate actions, a row lock on the player for every chip change, and one active round per player (partial unique index). Chips and round state change in the same transaction.

### API

Base path `/api`; errors are RFC 7807 `application/problem+json`.

| Method | Path | Returns |
|---|---|---|
| POST | `/players` | new player with 1,000 chips |
| GET | `/players/{id}` | player with chips, `canRefill` and stats |
| POST | `/players/{id}/refill` | player (only with fewer than 10 chips and no active round) |
| POST | `/players/{id}/rounds` | `{ "bet": 50 }` → deals a round (may already be settled) |
| GET | `/players/{id}/rounds/active` | the round in progress, or 204 |
| POST | `/players/{id}/rounds/{roundId}/actions` | `{ "action": "HIT", "expectedVersion": 0 }` → updated round |

Status codes: 400 invalid bet or unknown action, 404 unknown player or a round that isn't yours, 409 stale version / illegal action / round already in progress / refill not allowed, 422 not enough chips.

## Tests

```bash
make test
```

- **109 backend tests:** 102 engine unit tests (hand values, soft/hard aces, naturals and peek, S17, double, payouts, outcome mapping, deterministic replay from pinned seeds, illegal actions, engine purity) and 7 API tests against real Postgres via Testcontainers (full rounds, stale `expectedVersion` → 409, hidden hole card, another player's round → 404, refill rules). Docker must be running.
- **Frontend:** lint and type-checked production build.
- **200,000-round randomized check:** during development the engine was also run through 200,000 seeded rounds with random legal actions, checking totals, dealer draws, payouts and that every round replays identically. This was a one-off script and isn't part of `make test`.

## Local development

```bash
docker compose up -d db backend            # backend published on 127.0.0.1:8090 for dev
cd frontend && npm install && npm run dev  # Vite proxies /api to localhost:8090
```

## Production notes

- **Database:** Postgres runs as a single Deployment with a PVC to keep the demo simple. Production would use a StatefulSet or, better, a managed database with backups.
- **Secrets:** database credentials are plain dev values in a Kubernetes Secret and in `docker-compose.yml`. Production would use real secret management (a cloud secret manager, External Secrets or Sealed Secrets).
- **No auth:** players are anonymous, and the player UUID in `localStorage` acts as a bearer token. Anyone holding it can play as that player. Fine for play chips; production would put accounts and sessions in front of it.

## Submission

- [DECISIONS.md](DECISIONS.md): decisions, trade-offs and what's next.
- [TIME_LOG.md](TIME_LOG.md): time spent per phase.
- [transcripts/](transcripts/): the AI coding sessions.
- [PLAN.md](PLAN.md): the spec the project was built from.

### How AI was used

Claude Code was used throughout, one phase at a time, with a plan approved before each phase and every change reviewed before it was committed. See the "How AI was used" entry in [DECISIONS.md](DECISIONS.md) for exactly which parts were written by hand and which were generated.
