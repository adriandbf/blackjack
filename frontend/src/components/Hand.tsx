import type { CardDto } from '../api/types'
import { isHidden } from '../api/types'
import { Card } from './Card'
import styles from './Hand.module.css'

interface Props {
  label: string
  cards: CardDto[]
  value: number
  soft?: boolean
}

function total(cards: CardDto[], value: number, soft: boolean): string {
  if (cards.some(isHidden)) return `Showing ${value}`
  if (value > 21) return `Bust (${value})`
  if (cards.length === 2 && value === 21) return 'Blackjack!'
  return soft ? `Soft ${value}` : `${value}`
}

export function Hand({ label, cards, value, soft = false }: Props) {
  return (
    <section className={styles.hand} aria-label={label}>
      <div className={styles.header}>
        <h2 className={styles.label}>{label}</h2>
        <span className={styles.total}>{total(cards, value, soft)}</span>
      </div>
      <div className={styles.cards}>
        {cards.map((card, i) => (
          // Keyed by position: the hole card keeps its key when revealed, so it flips instead of remounting.
          <Card key={i} card={card} />
        ))}
      </div>
    </section>
  )
}
