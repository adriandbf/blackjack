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
