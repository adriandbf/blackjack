# Time log
 
Times are approximate, from session timestamps. Planning is counted separately from the build.
 
| Part | Area | Planned | Actual | Notes |
|---|---|---|---|---|
| Planning and spec review | prep | – | ~2:00 | Idea, stack and spec; plan reviewed and revised. |
| Phase 0: scaffold | infra | 0:20 | ~0:50 | Compose, Spring Boot, Vite, nginx. Incl. switch to Spring Boot 4.1, port and actuator hardening, clean rerun. |
| Phase 1: engine | backend | 0:50 | ~1:30 | API design, tests first, engine logic, two review rounds and three fixes. Over budget: most of the review time went here. |
| Phase 2: persistence + API | backend | 0:50 | ~0:30 | Entities, service with locking, DTO mapper, error handling, 7 API tests on Postgres. |
| Phase 3: playable UI | frontend | 0:50 | ~0:30 | Game loop, hole-card flip, live totals, refill, stale-player handling. Played through in the browser. |
| Phase 5: Kubernetes + README | infra / docs | 0:40 | ~0:25 | kind manifests, Makefile, README. Moved ahead of polish to protect the cut line. |
| Phase 4: polish | frontend | 0:30 | 0:00 | Skipped for time. Staggered dealer reveal is first in "What I'd do next". |
| Decisions log, time log, transcripts | docs | – | ~0:25 | Written alongside the phases. |
| **Build total (excl. planning)** | | **4:00** | **~4:10** | |
 