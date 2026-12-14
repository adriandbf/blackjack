import type { RoundDto } from '../api/types'
import { Hand } from './Hand'
import styles from './Table.module.css'

export function Table({ round }: { round: RoundDto | null }) {
  if (!round) {
    return (
      <div className={styles.table}>
        <p className={styles.empty}>Place your bet to deal a hand.</p>
      </div>
    )
  }
  const hand = round.playerHands[0]
  return (
    <div className={styles.table}>
      <Hand label="Dealer" cards={round.dealer.cards} value={round.dealer.value} />
      <p className={styles.rule}>Dealer stands on all 17s · Blackjack pays 3:2</p>
      <Hand label="You" cards={hand.cards} value={hand.value} soft={hand.soft} />
    </div>
  )
}
