# Decisions and trade-offs

## Summary
_To be written before submission:_

## Log

## Game: Blackjack, framed around hidden information
- **Decision:** Build single-player Blackjack.
- **Why:** The rules fit a 4-hour budget, and hidden information (hole card, deck order) makes server authority meaningful. It's the same problem Chess.com has with fair play: the server should never trust the client or leak anything to it.
- **Alternatives:** Connect 4 (simpler, no hidden information), checkers, chess (too many rules for the time).

## Family-friendly framing: play chips with a refill button
- **Decision:** Play chips only, no money symbols, and a "Refill to 1,000" button when you can't cover the minimum bet.
- **Why:** Keeps a casino game appropriate for a family platform, and is the simplest version that works.
- **Alternatives:** A roguelike score mode (score = peak chips, run ends when you can't bet). Cut for time; listed as a stretch goal.

## Server is authoritative; hidden information filtered in one place
- **Decision:** The server owns the shoe and validates every action. One DTO mapper decides what the client sees; the hole card is a `{"hidden": true}` placeholder until the round settles, and the seed is never sent.
- **Why:** One place to audit for leaks; the client can't cheat by reading responses.

## Round state: replay from seed + actions
- **Decision:** Store each round's seed and its list of actions, and rebuild the state by replaying them.
- **Why:** Tiny storage, deterministic tests, and hand history comes for free.
- **Alternatives:** Storing a state snapshot. Simpler reads, but more data and no built-in history. Trade-off: rule changes would break old replays (handled with `rules_version`).

## Fresh 6-deck shoe every round
- **Decision:** Shuffle a new 6-deck shoe for every round.
- **Why:** Realistic card mix, much simpler state, and it makes card counting pointless.
- **Alternatives:** A persistent shoe with a cut card; needed for the fair-play stretch goal.

## Bets in multiples of 10
- **Decision:** Bets must be multiples of 10 (chips 10/50/100/500).
- **Why:** 3:2 blackjack payouts are always whole numbers, so no rounding rule is needed.
- **Alternatives:** Rounding 3:2 payouts down, as many casinos do.

## Concurrency: each protection covers one case
- **Decision:** Explicit `expectedVersion` check for stale clients; JPA `@Version` for racing requests (the round row is touched on every action); `(round_id, seq)` primary key against duplicate actions; pessimistic lock on the player row for chip changes.
- **Why:** Double-clicks, two tabs and a refill racing a bet can't corrupt chips or round state.

## Spring Boot 4.1 instead of 3.5
- **Decision:** Use Spring Boot 4.1.x.
- **Why:** 3.5 reached end of open-source support in June 2026; starting a new project on it would mean no security patches.

## nginx removes the `/api` prefix
- **Decision:** `/api` exists only at the edge. nginx and the Vite dev proxy strip it; the backend serves routes at its root.
- **Why:** Kubernetes probes hit `/actuator/health/...` directly, and the backend doesn't need to know how it's exposed.
- **Alternatives:** A `/api` context path in Spring, which would change the probe paths.

## `bet` vs `stake`
- **Decision:** The database keeps the original bet; the API returns both `bet` (original) and `stake` (total on the table, 2× after a double).
- **Why:** The double can be worked out from the actions, and giving one field two meanings would be confusing.

## 422 for a Double you can't cover
- **Decision:** Return 422, the same as a bet larger than your chips.
- **Why:** Both mean "not enough chips", so the errors stay consistent. 409 is kept for actions that are illegal in the current state.

## Payout includes the stake
- **Decision:** `payout` is the total chips handed back at settlement, including the stake (a natural on a 10 bet returns 25, a win on 50 returns 100, a push returns the stake, a loss returns 0).
- **Why:** The service can add it straight back to the player's chips, and the engine, database and UI all use one meaning.
- **Alternatives:** Net winnings only (a natural on 10 returns 15), which needs extra arithmetic everywhere it's used.

## The engine knows card rules; the service knows chips
- **Decision:** The engine offers DOUBLE on any two-card hand. The service removes it from `allowedActions` when the remaining chips can't cover it, and rejects a forced DOUBLE with 422. Bet limits (10–500, multiples of 10) are also checked in the service.
- **Why:** Keeps the engine pure and testable, and replaying a round doesn't depend on what the player's chip balance was at the time.

## The turn ends automatically on 21
- **Decision:** Hitting to exactly 21 (or doubling to it) ends the player's turn and the dealer plays.
- **Why:** There's never a reason to hit on 21, so asking the player to stand is just an extra click. Most online blackjack works this way.

## The shuffle algorithm is pinned by a test
- **Decision:** The shoe is built in a fixed order, then shuffled with `Collections.shuffle(cards, new Random(seed))`, and a test checks that exact algorithm.
- **Why:** Rounds are stored as seed + actions, so any change to how the shoe is built or shuffled would silently change every stored round when replayed. The test turns that into a visible failure.

## Exposure: localhost-only dev port, health-only actuator
- **Decision:** The backend's dev port is bound to 127.0.0.1, the database isn't published, and actuator exposes only health.
- **Why:** Nothing beyond the app itself is reachable from the network, and `/api/actuator/*` can't leak config through nginx.

## Anonymous players
- **Decision:** No accounts; a player UUID kept in `localStorage`, and round routes nested under the player with an ownership check.
- **Why:** Auth is out of scope for 4 hours. The UUID acts as a bearer token, which is acceptable for a demo but not for production.

## Scope cuts
- **Decision:** The strategy coach, training mode and fair-play detection are stretch goals.
- **Why:** The brief values a well-built core game over features.

## Engine
**Decision:** The engine classes skeleton and the JUnit 5 + AssertJ tests were generated by Claude (Anthropic) from my API spec and test list. I reviewed the code and ran the tests myself, and I own it from here.

**Details settled while writing it:**
- **Deal order** follows the deal order (player, dealer upcard, player, dealer hole card)
- **Shoe build order** the pinned shuffle algorithm (fixed build order, then Collections.shuffle with new Random(seed)).
- **DOUBLE** is only allowed as the first action, on the two-card hand.
- **Hitting to exactly 21** ends the player's turn automatically, and the dealer plays.
- **Blackjack pays 3:2** with integer maths, so an odd stake would round down (a stake of 5 would return 12). In the game this never happens: bets are multiples of 10, so every stake is even (see entry 21).
- **`Payout.chipsReturned`** rejects a stake ≤ 0 (`IllegalArgumentException`) and a null outcome (`NullPointerException`).
- **`Hand`** computes its value and softness once, when it's created. It is soft when it has an Ace and the hard total + 10 ≤ 21, since only one Ace can ever count as 11.
- **`Round.apply`** checks `allowedActions()` before changing any state, so a refused action leaves the round unchanged.
- **`Rank.hardPoints()`** is a package-private helper (Ace = 1) used by `Hand`; it isn't part of the public API.

**Consequences:** The engine stays free of framework imports, and `EnginePurityTest` enforces that. Rule changes (for example, doubling after a hit, or a different blackjack payout) are made in `Round` and `Payout`.

## Single-hand internals behind a multi-hand API

**Context:** `Round.playerHands()` returns `List<Hand>`, but `Round` stores a single `Hand`.

**Decision:** Keep the internals single-hand on purpose. The public API already returns `List<Hand>`, so callers won't change. Turning the field into a list wouldn't make split work on its own. Real split support also needs a stake and an outcome for each hand, which means a per-hand state object, not just a list of cards.

**Consequences:** Adding split later changes `Round`'s internals and adds per-hand stake and outcome. The API mapper and the stored action history keep their shape.

## Blackjack payout uses integer maths; bet rules live in the service

**Context:** `Payout.chipsReturned` pays 3:2 as `stake * 5 / 2`, which would round down for odd stakes.

**Decision:** Keep it as it is. Rounding can't happen, because bets are multiples of 10, and the service and the database enforce that. The engine doesn't reject other stakes, because that would tie it to the table's betting rules, which belong in the service.

**Consequences:** If the minimum bet or step ever changes to allow amounts that aren't even, the 3:2 rounding rule has to be decided explicitly at that point.

## Rules version constant

**Decision:** `Round.RULES_VERSION` (currently `1`) is stored in each round's `rules_version` column. When the service replays a stored round, it checks the stored version against this constant. That makes the column something the service actually checks, not just a label. Bump the version for any rule change that could change the result of a replay: deal order, shuffle, dealer policy, allowed actions or payouts.

## Shuffle seed has 48 bits of entropy (known limit)

**Context:** `Shoe.shuffled(long seed)` uses `java.util.Random`, which keeps only 48 bits of the seed, so it can produce at most 2^48 different shoe orders out of 312!/(6!)^52.

**Decision:** Accept this for now. It's harmless for play chips.

**Consequences:** If the stretch goal of letting players verify the shuffle goes ahead, the shuffle needs a seeded generator with more state (for example, a SHA-256-based stream from a committed server seed plus a client seed). That changes shoe order, so `RULES_VERSION` gets bumped.

## Engine state stays consistent when an action fails

**Decision:** `Round.apply` checks the action is allowed, then draws the card before recording the action or doubling the stake. A refused action or a failed player draw leaves the round unchanged. `allowedActions()` always returns a fresh `EnumSet`, including when it's empty, so callers can safely use `EnumSet.copyOf` on it.

**Known limit:** If the shoe ran out partway through the dealer's draws, the round would be left half-finished. With one 312-card shoe per round, that can't happen.

### How AI was used
- **Decision:** I write the game engine myself; Claude Code writes the tests first from the spec, then reviews my code. AI handles boilerplate (Dockerfiles, Kubernetes files, nginx, CSS scaffolding), and I approve a plan before each phase.
- **Why:** The engine is the part I need to own; the boilerplate is where AI saves the most time.