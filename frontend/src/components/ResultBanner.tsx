import type { Outcome, RoundDto } from '../api/types'
import styles from './ResultBanner.module.css'

const TEXT: Record<Outcome, string> = {
  PLAYER_BLACKJACK: 'Blackjack! You win.',
  WIN: 'You win!',
  DEALER_BUST: 'Dealer busts! You win.',
  PUSH: 'Push.',
  LOSS: 'Dealer wins.',
  PLAYER_BUST: 'Bust! Dealer wins.',
  DEALER_BLACKJACK: 'Dealer has blackjack.',
}

const TONE: Record<Outcome, 'win' | 'push' | 'loss'> = {
  PLAYER_BLACKJACK: 'win',
  WIN: 'win',
  DEALER_BUST: 'win',
  PUSH: 'push',
  LOSS: 'loss',
  PLAYER_BUST: 'loss',
  DEALER_BLACKJACK: 'loss',
}

function change(round: RoundDto): string {
  const net = (round.payout ?? 0) - round.stake
  if (net > 0) return `+${net} chips`
  if (net < 0) return `−${-net} chips`
  return 'Bet returned'
}

/** Always rendered so screen readers announce the result when it appears. */
export function ResultBanner({ round }: { round: RoundDto | null }) {
  const outcome = round?.status === 'SETTLED' ? round.outcome : null
  return (
    <div className={styles.live} aria-live="polite">
      {round && outcome && (
        <div className={`${styles.banner} ${styles[TONE[outcome]]}`}>
          <strong>{TEXT[outcome]}</strong> <span>{change(round)}</span>
        </div>
      )}
    </div>
  )
}
