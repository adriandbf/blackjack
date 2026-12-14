# Blackjack: Chess.com Product Engineering Take-Home

Implementation plan and spec.

---

## 1. Idea (for the README)

A polished, family-friendly, single-player Blackjack table played with **play chips only**: no money, no purchases, and a refill button whenever you run low.

The server is authoritative: it owns the shuffled shoe, validates every action, and never exposes hidden information (the dealer's hole card, the deck order) to the client until it is revealed.

Why a hidden-information game: the interesting problem is the same one Chess.com has with fair play. The server should never trust the client or leak anything to it.

---

## 2. Game Rules (exact scope)

**Base (must ship):**
- One player vs dealer. 6-deck shoe (realistic card mix), freshly shuffled each round. Reshuffling every round keeps state simple and makes card counting pointless (noted as a trade-off).
- Bet before the deal: min 10, max 500, **multiples of 10 only**, and no more than current chips. Chip buttons 10/50/100/500. Multiples of 10 keep 3:2 blackjack payouts whole (a 10 bet wins 15), so no rounding rule is needed. The bet is taken from the player's chips at the deal.
- Deal: player 2 cards face up, dealer 1 up + 1 hole card.
- Dealer peek: dealer blackjack is revealed and settled immediately (both blackjack = push).
- Player natural blackjack pays **3:2** and settles immediately.
- Actions: **Hit**, **Stand**, **Double** (first two cards only; the chips left after the original bet was taken must cover a second bet of the same size; draws exactly one card then auto-stands).
- Bust loses immediately; dealer doesn't play.
- Dealer draws to 17, **stands on soft 17** (S17).
- Win pays 1:1, push returns the bet, loss forfeits it.
- Outcomes and how stats count them: `PLAYER_BLACKJACK`, `WIN` and `DEALER_BUST` count as wins; `PUSH` as a push; `LOSS`, `PLAYER_BUST` and `DEALER_BLACKJACK` as losses. `DEALER_BUST` is separate so the banner can say "Dealer busts!".
- Ace = 11 unless that busts, then 1. A "soft" hand has an Ace that can still count as either 1 or 11 without busting (A+6 = soft 17, i.e. 7 or 17); once the Ace can only count as 1, the hand is "hard".
- Player starts with 1,000 chips. **"Refill to 1,000"** button, available only when chips are below the minimum bet and no round is in progress.

**Stretch (only after polish):** Split (one split; split aces get one card), Insurance, Surrender.

---

## 3. Tech stack

| Layer | Choice |
|---|---|
| Backend | Java 21, Spring Boot 4.1.x (Web MVC, Data JPA, Validation, Actuator), Maven |
| DB | PostgreSQL 16, Flyway migrations |
| Frontend | React 19 + Vite + TypeScript, plain CSS (CSS variables + modules) |
| Serving | nginx serves the built frontend and proxies `/api` → backend |
| Local run | `docker compose up --build` |
| Infra | Kubernetes manifests + kind; `make k8s` |
| Tests | JUnit 5 + AssertJ (engine), `@WebMvcTest`/`@SpringBootTest` (API), Vitest (optional, a few frontend utils) |

Cards are drawn with our own CSS/SVG (rank + suit symbols), with no third-party card art.

---

## 4. Architecture

```
Browser (React)
   │  fetch /api/...
   ▼
nginx (frontend container) ──/api──▶ Spring Boot API (stateless, N replicas)
                                         │  controller → service → engine (pure Java)
                                         ▼
                                     PostgreSQL
```

**Backend packages** (`com.adrian.blackjack`):
- `engine`: **pure Java, no Spring, no I/O.** `Card`, `Rank`, `Suit`, `Shoe` (seeded), `Hand` (value, isSoft, isBlackjack, isBust), `Round` (state machine; holds the player's hands as a `List<Hand>` with one element, so split can be added later without a rewrite), `Action`, `Outcome`, `Payout`, `DealerPolicy`.
- `round`: JPA entities, repositories, `RoundService` (transactions, chip accounting), `RoundController`.
- `player`: `Player` entity, `PlayerService` (incl. refill rule), `PlayerController`.
- `api`: DTOs + mapper (**the only place hidden information is filtered**), global exception handler (RFC 7807 `ProblemDetail`).

**Round state machine:**
```
deal ──▶ PLAYER_TURN ──stand / 21 / double──▶ DEALER_TURN ──▶ SETTLED
   │          └──bust───────────────────────────────────────▶ SETTLED
   └──natural or dealer blackjack───────────────────────────▶ SETTLED
```
`DEALER_TURN` is never stored: the dealer plays out synchronously inside the request that ends the player's turn, so only `PLAYER_TURN` and `SETTLED` are saved.

**State persistence: replay from seed + actions:**
- A round stores its `seed` (from `SecureRandom`) and an ordered list of actions.
- `Round.replay(seed, bet, actions)` rebuilds the exact state: shuffle with `new Random(seed)`, deal, apply actions.
- Pros: tiny storage, free hand history, deterministic tests.
- Cons: recomputes on every request (trivial at <10 actions); rule changes break old replays (handled with `rules_version`).

**Hidden information:** while `PLAYER_TURN`, the response has the dealer upcard plus a `{"hidden": true}` placeholder, and never includes the seed or the rest of the shoe. After `SETTLED`, the full dealer hand is revealed. Every round response (including history) goes through the same mapper, and history only returns settled rounds.

**Consistency / double-submit protection:**
Each protection covers a different case:
- **Stale client** (e.g. two tabs): every action sends `expectedVersion`; the service compares it with `round.version` explicitly and returns 409 on mismatch. JPA's `@Version` alone doesn't do this, since it never sees the client's value.
- **Two requests racing on the same round:** `rounds.version` is a JPA `@Version`. Every action also updates the round row itself (`updated_at`), so the version is bumped even when the only new data is a `round_actions` row; the losing transaction gets an optimistic lock failure → 409.
- **Duplicate action rows:** the `(round_id, seq)` primary key is the last line of defence.
- **Chips:** the player row is locked with `@Lock(PESSIMISTIC_WRITE)` (`SELECT … FOR UPDATE`) in deal, double, settle and refill, so a refill and a bet (or two quick deal clicks) can't interleave between "check chips" and "change chips". Always lock the player before the round to keep one lock order.
- Taking the bet and paying out winnings happen in the same `@Transactional` as the round state change, so chips and round state can never disagree.
- Only one active round per player (partial unique index); refill rejected while a round is active.
- **Ownership:** round routes are nested under the player, and the service checks that the round belongs to that player (404 otherwise). With no auth, the player UUID acts as a bearer token; noted as a trade-off.

---

## 5. Database schema (Flyway `V1__init.sql`)

```sql
CREATE TABLE players (
  id          UUID PRIMARY KEY,
  chips       INTEGER NOT NULL CHECK (chips >= 0),
  refills     INTEGER NOT NULL DEFAULT 0,
  created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE rounds (
  id            UUID PRIMARY KEY,
  player_id     UUID NOT NULL REFERENCES players(id),
  bet           INTEGER NOT NULL CHECK (bet > 0 AND bet % 10 = 0),
  seed          BIGINT NOT NULL,
  status        VARCHAR(16) NOT NULL,          -- PLAYER_TURN | SETTLED
  outcome       VARCHAR(24),                   -- PLAYER_BLACKJACK | WIN | DEALER_BUST | PUSH | LOSS | PLAYER_BUST | DEALER_BLACKJACK
  payout        INTEGER,                       -- chips returned at settle
  rules_version SMALLINT NOT NULL DEFAULT 1,
  version       INTEGER NOT NULL DEFAULT 0,
  created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),   -- touched on every action to bump version
  settled_at    TIMESTAMPTZ
);
CREATE UNIQUE INDEX one_active_round_per_player
  ON rounds(player_id) WHERE status <> 'SETTLED';

CREATE TABLE round_actions (
  round_id        UUID NOT NULL REFERENCES rounds(id) ON DELETE CASCADE,
  seq             SMALLINT NOT NULL,
  action          VARCHAR(8) NOT NULL,         -- HIT | STAND | DOUBLE
  created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
  PRIMARY KEY (round_id, seq)
);
```

Players are anonymous: created on first visit, UUID kept in `localStorage`. (No auth; trade-off noted.)

---

## 6. API contract

Base path `/api`. JSON. Errors are `application/problem+json`.

The `/api` prefix exists only at the edge: nginx strips it (`proxy_pass http://backend:8080/;`) and the Vite dev server proxies `/api` the same way. The backend itself serves `/players/...` and `/actuator/...` at its root, so k8s probes use `/actuator/health/...`.

| Method | Path | Body | Returns |
|---|---|---|---|
| POST | `/players` | none | `PlayerDto` (new player, 1,000 chips) |
| GET | `/players/{id}` | none | `PlayerDto` incl. stats |
| POST | `/players/{id}/refill` | none | `PlayerDto` (only if chips < 10 and no active round) |
| POST | `/players/{id}/rounds` | `{ "bet": 50 }` | `RoundDto` (deals; may already be SETTLED) |
| GET | `/players/{id}/rounds/active` | none | `RoundDto` or 204 (resume after refresh) |
| POST | `/players/{id}/rounds/{roundId}/actions` | `{ "action": "HIT", "expectedVersion": 0 }` | `RoundDto` |
| GET | `/players/{id}/rounds?limit=20` | none | recent settled `RoundSummaryDto[]` (stretch, for the history drawer) |

```jsonc
// RoundDto
{
  "id": "…", "status": "PLAYER_TURN", "version": 1, "bet": 50, "stake": 50,
  "playerHands": [ { "cards": [{"rank":"A","suit":"S"},{"rank":"7","suit":"H"}], "value": 18, "soft": true } ],
  "dealer": { "cards": [{"rank":"9","suit":"D"}, {"hidden": true}], "value": 9 },
  "allowedActions": ["HIT","STAND","DOUBLE"],
  "outcome": null, "payout": null, "chips": 950
}

// PlayerDto
{ "id": "…", "chips": 950, "canRefill": false,
  "stats": { "handsPlayed": 12, "wins": 5, "pushes": 1, "losses": 6 } }
```

`bet` is the original bet (as stored in `rounds.bet`); `stake` is the total on the table (`2 × bet` after a double). `version` starts at 0 when the round is created. The seed is never sent, even after settlement.

Errors: 400 invalid bet (not a multiple of 10, out of range) / unknown action, 404 not found or round belongs to another player, 409 illegal action for the state / stale `expectedVersion` / active round exists / refill not allowed, 422 not enough chips (a bet above current chips, or a Double the remaining chips can't cover).

---

## 7. Frontend

**Layout:** green felt table; dealer hand top, player hand bottom; chip count + bet controls; action bar; result banner; small stats bar (chips, hands, win rate). Refill button appears in place of the bet controls when chips are below the minimum.

**Components:** `App`, `Table`, `Hand`, `Card` (CSS-drawn, flip animation for the hole card), `BetControls`, `ActionBar`, `ResultBanner`, `RefillPrompt`, `StatsBar`, `HistoryDrawer` (stretch).

**State:** a `useBlackjack()` hook around an `api.ts` client. The server response is the source of truth; the client only animates the difference between the previous and new `RoundDto`.

**Stale player ID:** on load, `GET /players/{id}` with the stored UUID; on 404 (e.g. after `docker compose down -v`), quietly create a new player and replace the stored ID.

**Polish checklist:**
- **Keep:** hole-card flip, live totals and keyboard shortcuts.
- **Drop first if short on time:** chip count ticking, staggered dealer draws, Vitest, history drawer.
- Deal animation (cards slide from the shoe), staggered dealer draws, hole-card flip on reveal, chip count ticking up/down.
- Buttons disabled while a request is pending (plus the server-side version check).
- Keyboard shortcuts: `H` hit, `S` stand, `D` double, `Space`/`Enter` deal again; shown on buttons.
- Live totals ("Soft 18"), clear win/lose/push banner with chip change ("Dealer busts!" for `DEALER_BUST`).
- Resume the active round on refresh; friendly error messages.
- Responsive to ~360px; `aria-live` announces results; cards have labels ("Ace of spades"); respects `prefers-reduced-motion`.
- Wording says "chips", with no money symbols anywhere.

---

## 8. Infrastructure

**docker-compose.yml:** `db` (postgres:16-alpine, healthcheck, named volume), `backend` (multi-stage: maven build → eclipse-temurin:21-jre, waits for healthy db), `frontend` (multi-stage: node build → nginx:alpine with `nginx.conf` proxying `/api`). App at `http://localhost:8080`. For development the backend is also published on `http://localhost:8090`, bound to 127.0.0.1 only (direct curl, and the Vite dev proxy target for `npm run dev`).

**k8s/** (namespace `blackjack`):
- `postgres`: Secret, PVC, Deployment (1 replica), Service. A Deployment + PVC keeps it simple; production would use a StatefulSet or a managed database.
- `backend`: ConfigMap (DB URL), Deployment (**2 replicas** to show it holds no state), readiness/liveness on `/actuator/health/readiness|liveness`, resource requests/limits, Service.
- `frontend`: Deployment, Service (NodePort mapped via kind config).
- `kind-config.yaml` with `extraPortMappings` → app on `localhost:8081`.

**Makefile:** `make up` (compose), `make down`, `make test`, `make k8s` (create kind cluster if missing, build images, `kind load docker-image`, `kubectl apply -k k8s/`, wait for rollout), `make k8s-down`. Test `make k8s` from a clean machine before submitting: a broken k8s path is worse than a simple one that works.

---

## 9. Repo layout

```
blackjack/
├── README.md              # one-command run, screenshots, features, architecture
├── DECISIONS.md           # decisions, trade-offs, what's next
├── TIME_LOG.md
├── PLAN.md
├── transcripts/
├── Makefile
├── docker-compose.yml
├── backend/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/{main,test}/java/com/adrian/blackjack/{engine,round,player,api}
│       └── src/main/resources/{application.yml, db/migration/V1__init.sql}
├── frontend/
│   ├── Dockerfile
│   ├── nginx.conf
│   └── src/{api,components,hooks,styles}
└── k8s/
    ├── kustomization.yaml
    ├── kind-config.yaml
    └── {namespace,postgres,backend,frontend}.yaml
```

---

## 10. Stretch goals and future features

- **Strategy coach:** compare each decision to basic strategy (S17, 6 decks) and show a post-hand review with an accuracy score. Needs an `optimal_action` column on `round_actions`, a `/players/{id}/rounds/{roundId}/review` endpoint, a coach panel and an optional hint toggle. Test known entries (hard 16 vs 10 → hit, soft 18 vs 9 → hit, 11 vs 6 → double, hard 12 vs 4 → stand).
- **Training mode:** play one-off practice hands to learn basic strategy, with no chips at stake. Each decision gets instant feedback (correct play and a short explanation), and the player can focus on hard totals, soft totals or pairs. Reuses the strategy coach's basic strategy table.
- Split, insurance, surrender; configurable rules (H17, deck count) via `rules_version`.
- **Score mode:** roguelike runs where the score is peak chips and the run ends when you can't bet, with personal bests and a leaderboard.
- **Fair-play detection (pairs with score mode):** persistent shoe with a cut card, server-side Hi-Lo count, and flags for runs whose bets correlate with the true count, sent for review, never banned automatically, since behaviour alone can't tell mental counting from assisted counting.
- Seed commit/reveal so players can check the shuffle was fair.
- Accounts/auth.
- Round history drawer (`GET /players/{id}/rounds`).
- Hand replay viewer (already possible from seed + actions).
- Card-counting trainer mode.
- Multiplayer table over WebSockets.
- Observability (structured logs, Prometheus metrics) and CI (GitHub Actions: test + build images).
