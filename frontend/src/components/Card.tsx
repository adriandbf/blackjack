import type { CardDto } from '../api/types'
import { isHidden } from '../api/types'
import styles from './Card.module.css'

const SUITS = {
  S: { symbol: '♠', name: 'spades', red: false },
  H: { symbol: '♥', name: 'hearts', red: true },
  D: { symbol: '♦', name: 'diamonds', red: true },
  C: { symbol: '♣', name: 'clubs', red: false },
} as const

const RANK_NAMES: Record<string, string> = { A: 'Ace', K: 'King', Q: 'Queen', J: 'Jack' }

/**
 * CSS-drawn card. A hidden card shows its back; when the same Card (same key) receives the real card,
 * the inner element rotates, so the hole card flips in place.
 */
export function Card({ card }: { card: CardDto }) {
  const hidden = isHidden(card)
  const face = hidden ? null : { rank: card.rank, suit: SUITS[card.suit] }
  const label = face ? `${RANK_NAMES[face.rank] ?? face.rank} of ${face.suit.name}` : 'Face-down card'

  return (
    <div className={styles.card} role="img" aria-label={label}>
      <div className={`${styles.inner} ${hidden ? styles.showBack : ''}`}>
        <div className={`${styles.face} ${styles.front} ${face?.suit.red ? styles.red : ''}`} aria-hidden="true">
          {face && (
            <>
              <span className={styles.corner}>
                {face.rank}
                <br />
                {face.suit.symbol}
              </span>
              <span className={styles.pip}>{face.suit.symbol}</span>
              <span className={`${styles.corner} ${styles.bottom}`}>
                {face.rank}
                <br />
                {face.suit.symbol}
              </span>
            </>
          )}
        </div>
        <div className={`${styles.face} ${styles.back}`} aria-hidden="true" />
      </div>
    </div>
  )
}
