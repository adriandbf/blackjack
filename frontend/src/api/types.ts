// Mirrors the backend DTOs (PLAN.md section 6).

export type Suit = 'C' | 'D' | 'H' | 'S'
export type VisibleCard = { rank: string; suit: Suit }
export type HiddenCard = { hidden: true }
export type CardDto = VisibleCard | HiddenCard

export type Action = 'HIT' | 'STAND' | 'DOUBLE'
export type RoundStatus = 'PLAYER_TURN' | 'SETTLED'
export type Outcome =
  | 'PLAYER_BLACKJACK'
  | 'WIN'
  | 'DEALER_BUST'
  | 'PUSH'
  | 'LOSS'
  | 'PLAYER_BUST'
  | 'DEALER_BLACKJACK'

export interface HandDto {
  cards: CardDto[]
  value: number
  soft: boolean
}

export interface DealerDto {
  cards: CardDto[]
  value: number
}

export interface RoundDto {
  id: string
  status: RoundStatus
  version: number
  bet: number
  stake: number
  playerHands: HandDto[]
  dealer: DealerDto
  allowedActions: Action[]
  outcome: Outcome | null
  payout: number | null
  chips: number
}

export interface StatsDto {
  handsPlayed: number
  wins: number
  pushes: number
  losses: number
}

export interface PlayerDto {
  id: string
  chips: number
  canRefill: boolean
  stats: StatsDto
}

export const isHidden = (card: CardDto): card is HiddenCard => 'hidden' in card
