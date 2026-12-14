# Decisions and trade-offs
 
## Summary
 
1. **A hidden-information game with an authoritative server.** I picked Blackjack because its interesting problem is the same one Chess.com has with fair play: the server should never trust the client or leak anything to it. The server owns the shoe and validates every action, and a single mapper decides what the client sees. The hole card is only `{"hidden": true}` until the round settles, and the seed is never sent.
2. **Rounds are stored as a seed plus a list of actions, and replayed through a pure Java engine.** Storage is tiny, tests are deterministic, and hand history comes for free. The engine has no framework code (enforced by a test), the shuffle algorithm is pinned by a test, and a rules version guards stored rounds against rule changes. Beyond 109 automated tests (102 engine, 7 API against real Postgres), a one-off 200,000-round random-play check confirmed every result and every replay.
3. **Each concurrency risk has its own protection.** Stale tabs get a version check (409), racing requests get optimistic locking, duplicate actions hit a primary key, and every action locks the player row. Double-clicks, two tabs, or a refill racing a bet can't corrupt chips or round state.
4. **A well-built core over more features.** Single player with hit, stand and double, play chips with a refill, Docker Compose for a one-command run, and Kubernetes manifests tested on kind. The strategy coach, split and fair-play detection were cut to protect the core.
 
**AI use:** see "How AI was used" at the end of this file.
 
### What I'd do next with more time
- Stagger the dealer's reveal (flip, then one card at a time) so the dealer's turn feels played rather than instant.
- A strategy coach that reviews each decision against basic strategy, then a training mode built on it.
- Split, insurance and surrender (the engine's API already returns a list of hands).
- A score mode with a leaderboard, plus fair-play detection: a persistent shoe, a server-side count, and flags for bets that follow the count, sent for review and never banned automatically.
- Accounts and auth, CI, and metrics.
 
## Log
 
### Game: Blackjack, framed around hidden information
- **Decision:** Build single-player Blackjack.
- **Why:** The rules fit a 4-hour budget, and hidden information (hole card, deck order) makes server authority meaningful. It's the same problem Chess.com has with fair play: the server should never trust the client or leak anything to it.
- **Alternatives:** Connect 4 (simpler, no hidden information), checkers, chess (too many rules for the time).
 
### Family-friendly framing: play chips with a refill button
- **Decision:** Play chips only, no money symbols, and a "Refill to 1,000" button when you can't cover the minimum bet.
- **Why:** Keeps a casino game appropriate for a family platform, and is the simplest version that works.
- **Alternatives:** A roguelike score mode (score = peak chips, run ends when you can't bet). Cut for time; listed as a stretch goal.
 
### Server is authoritative; hidden information filtered in one place
- **Decision:** The server owns the shoe and validates every action. One DTO mapper decides what the client sees; the hole card is a `{"hidden": true}` placeholder until the round settles, and the seed is never sent.
- **Why:** One place to audit for leaks; the client can't cheat by reading responses.
 
### Round state: replay from seed + actions
- **Decision:** Store each round's seed and its list of actions, and rebuild the state by replaying them.
- **Why:** Tiny storage, deterministic tests, and hand history comes for free.
- **Alternatives:** Storing a state snapshot. Simpler reads, but more data and no built-in history. Trade-off: rule changes would break old replays (handled with `rules_version`).
 
### Fresh 6-deck shoe every round
- **Decision:** Shuffle a new 6-deck shoe for every round.
- **Why:** Realistic card mix, much simpler state, and it makes card counting pointless.
- **Alternatives:** A persistent shoe with a cut card; needed for the fair-play stretch goal.
 
### Bets in multiples of 10
- **Decision:** Bets must be multiples of 10 (chips 10/50/100/500).
- **Why:** 3:2 blackjack payouts are always whole numbers, so no rounding rule is needed.
- **Alternatives:** Rounding 3:2 payouts down, as many casinos do.
 
### Concurrency: each protection covers one case
- **Decision:** Explicit `expectedVersion` check for stale clients; JPA `@Version` for racing requests (the round row is touched on every action); `(round_id, seq)` primary key against duplicate actions; pessimistic lock on the player row for chip changes.
- **Why:** Double-clicks, two tabs and a refill racing a bet can't corrupt chips or round state.
 
### Spring Boot 4.1 instead of 3.5
- **Decision:** Use Spring Boot 4.1.x.
- **Why:** 3.5 reached end of open-source support in June 2026; starting a new project on it would mean no security patches.
 
### nginx removes the `/api` prefix
- **Decision:** `/api` exists only at the edge. nginx and the Vite dev proxy strip it; the backend serves routes at its root.
- **Why:** Kubernetes probes hit `/actuator/health/...` directly, and the backend doesn't need to know how it's exposed.
- **Alternatives:** A `/api` context path in Spring, which would change the probe paths.
 
### `bet` vs `stake`
- **Decision:** The database keeps the original bet; the API returns both `bet` (original) and `stake` (total on the table, 2× after a double).
- **Why:** The double can be worked out from the actions, and giving one field two meanings would be confusing.
 
### 422 for a Double you can't cover
- **Decision:** Return 422, the same as a bet larger than your chips.
- **Why:** Both mean "not enough chips", so the errors stay consistent. 409 is kept for actions that are illegal in the current state.
 
### Payout includes the stake
- **Decision:** `payout` is the total chips handed back at settlement, including the stake (a natural on a 10 bet returns 25, a win on 50 returns 100, a push returns the stake, a loss returns 0).
- **Why:** The service can add it straight back to the player's chips, and the engine, database and UI all use one meaning.
- **Alternatives:** Net winnings only (a natural on 10 returns 15), which needs extra arithmetic everywhere it's used.
 
### The engine knows card rules; the service knows chips
- **Decision:** The engine offers DOUBLE on any two-card hand. The service removes it from `allowedActions` when the remaining chips can't cover it, and rejects a forced DOUBLE with 422. Bet limits (10–500, multiples of 10) are also checked in the service.
- **Why:** Keeps the engine pure and testable, and replaying a round doesn't depend on what the player's chip balance was at the time.
 
### The turn ends automatically on 21
- **Decision:** Hitting to exactly 21 (or doubling to it) ends the player's turn and the dealer plays.
- **Why:** There's never a reason to hit on 21, so asking the player to stand is just an extra click. Most online blackjack works this way.
 
### The shuffle algorithm is pinned by a test
- **Decision:** The shoe is built in a fixed order, then shuffled with `Collections.shuffle(cards, new Random(seed))`, and a test checks that exact algorithm.
- **Why:** Rounds are stored as seed + actions, so any change to how the shoe is built or shuffled would silently change every stored round when replayed. The test turns that into a visible failure.
 
### Exposure: localhost-only dev port, health-only actuator
- **Decision:** The backend's dev port is bound to 127.0.0.1, the database isn't published, and actuator exposes only health.
- **Why:** Nothing beyond the app itself is reachable from the network, and `/api/actuator/*` can't leak config through nginx.
 
### Anonymous players
- **Decision:** No accounts; a player UUID kept in `localStorage`, and round routes nested under the player with an ownership check.
- **Why:** Auth is out of scope for 4 hours. The UUID acts as a bearer token, which is acceptable for a demo but not for production.
 
### Scope cuts
- **Decision:** The strategy coach, training mode and fair-play detection are stretch goals.
- **Why:** The brief values a well-built core game over features.
 
### Engine
**Decision:** Claude generated the engine's class skeletons (signatures from my API spec) and the JUnit 5 + AssertJ tests from my test list. I implemented the logic myself, then had it reviewed and applied the fixes.
 
**Details settled while writing it:**
- **Deal order:** player, dealer upcard, player, dealer hole card, all from the front of the shoe.
- **Shoe build order:** fixed build order, then `Collections.shuffle` with `new Random(seed)` (see "The shuffle algorithm is pinned by a test").
- **DOUBLE** is only allowed as the first action, on the two-card hand.
- **Hitting to exactly 21** ends the player's turn automatically, and the dealer plays.
- **Blackjack pays 3:2** with integer maths, so an odd stake would round down (a stake of 5 would return 12). In the game this never happens: bets are multiples of 10, so every stake is even (see "Blackjack payout uses integer maths").
- **`Payout.chipsReturned`** rejects a stake ≤ 0 (`IllegalArgumentException`) and a null outcome (`NullPointerException`).
- **`Hand`** computes its value and softness once, when it's created. It is soft when it has an Ace and the hard total + 10 ≤ 21, since only one Ace can ever count as 11.
- **`Round.apply`** checks `allowedActions()` before changing any state, so a refused action leaves the round unchanged.
- **`Rank.hardPoints()`** is a package-private helper (Ace = 1) used by `Hand`; it isn't part of the public API.
 
**Consequences:** The engine stays free of framework imports, and `EnginePurityTest` enforces that. Rule changes (for example, doubling after a hit, or a different blackjack payout) are made in `Round` and `Payout`.
 
### Single-hand internals behind a multi-hand API
 
**Context:** `Round.playerHands()` returns `List<Hand>`, but `Round` stores a single `Hand`.
 
**Decision:** Keep the internals single-hand on purpose. The public API already returns `List<Hand>`, so callers won't change. Turning the field into a list wouldn't make split work on its own. Real split support also needs a stake and an outcome for each hand, which means a per-hand state object, not just a list of cards.
 
**Consequences:** Adding split later changes `Round`'s internals and adds per-hand stake and outcome. The API mapper and the stored action history keep their shape.
 
### Blackjack payout uses integer maths; bet rules live in the service
 
**Context:** `Payout.chipsReturned` pays 3:2 as `stake * 5 / 2`, which would round down for odd stakes.
 
**Decision:** Keep it as it is. Rounding can't happen, because bets are multiples of 10, and the service and the database enforce that. The engine doesn't reject other stakes, because that would tie it to the table's betting rules, which belong in the service.
 
**Consequences:** If the minimum bet or step ever changes to allow amounts that aren't even, the 3:2 rounding rule has to be decided explicitly at that point.
 
### Rules version constant
 
**Decision:** `Round.RULES_VERSION` (currently `1`) is stored in each round's `rules_version` column. When the service replays a stored round, it checks the stored version against this constant. That makes the column something the service actually checks, not just a label. Bump the version for any rule change that could change the result of a replay: deal order, shuffle, dealer policy, allowed actions or payouts.
 
### Shuffle seed has 48 bits of entropy (known limit)
 
**Context:** `Shoe.shuffled(long seed)` uses `java.util.Random`, which keeps only 48 bits of the seed, so it can produce at most 2^48 different shoe orders out of 312!/(6!)^52.
 
**Decision:** Accept this for now. It's harmless for play chips.
 
**Consequences:** If the stretch goal of letting players verify the shuffle goes ahead, the shuffle needs a seeded generator with more state (for example, a SHA-256-based stream from a committed server seed plus a client seed). That changes shoe order, so `RULES_VERSION` gets bumped.
 
### Engine state stays consistent when an action fails
 
**Decision:** `Round.apply` checks the action is allowed, then draws the card before recording the action or doubling the stake. A refused action or a failed player draw leaves the round unchanged. `allowedActions()` always returns a fresh `EnumSet`, including when it's empty, so callers can safely use `EnumSet.copyOf` on it.
 
**Known limit:** If the shoe ran out partway through the dealer's draws, the round would be left half-finished. With one 312-card shoe per round, that can't happen.
 
### Dealer policy is a static method, not an enum
- **Decision:** `DealerPolicy` is a final class with a static `shouldHit(Hand)`: the dealer hits below 17 and stands on every 17, soft 17 included (S17).
- **Why:** The game has one dealer rule, so a one-value enum was future-proofing with nothing to choose between.
- **Consequences:** Supporting hit-soft-17 later means an enum or interface chosen per round, and a `RULES_VERSION` bump.
 
### API tests run against real Postgres (Testcontainers)
- **Decision:** API tests start a real Postgres container and run the Flyway migration as written.
- **Why:** H2 doesn't behave the same for the partial unique index or `SELECT … FOR UPDATE`, which are exactly what the concurrency protections rely on.
- **Consequences:** `./mvnw test` needs Docker running.
 
### Every action locks the player row first
- **Decision:** Every round action locks the player row before loading the round, not only actions that move chips.
- **Why:** Almost any action can settle the round and pay out, so "always lock the player" is the simplest correct rule, and it keeps one lock order.
 
### A stale player ID quietly becomes a new player
- **Decision:** If the player ID stored in the browser returns 404 (for example after `docker compose down -v`), the UI creates a new player without showing an error.
- **Why:** Reviewers rerunning the project from scratch would otherwise hit an error on first load.
 
### Kubernetes before polish
- **Decision:** When the build ran behind schedule, I moved Kubernetes and the README ahead of the polish phase.
- **Why:** The brief requires Kubernetes, and a submittable project after the UI phase mattered more than animations.
 
## How AI was used
- **Planning:** I worked out the idea, scope and spec.
- **Engine:** I designed the engine's public API and edited the test list. Claude Code wrote the tests first, and Claude generated the class skeletons from my spec. I implemented the logic, caught where the generated skeletons didn't match the design I'd approved (`DealerPolicy` as an enum instead of a static method, and the wrong package), and applied three fixes from a code review: an empty `EnumSet` on settled rounds, drawing before recording, and the rules version constant.
- **API, UI and infrastructure:** generated by Claude Code from a plan I approved for each phase. I reviewed the parts that carry the project's main claims: the mapper that hides the hole card, the locking and check order in the service, the error handler, and the tests. I also played through the UI in the browser.
- **Control:** every phase started with a plan I approved or changed, nothing was committed without my review, and I reordered the phases myself (Kubernetes before polish) when we fell behind. The full transcripts are in `transcripts/`.