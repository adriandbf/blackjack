import { MIN_BET, maxBet } from '../hooks/useBlackjack'
import styles from './Controls.module.css'

const CHIPS = [10, 50, 100, 500]

interface Props {
  bet: number
  chips: number
  disabled: boolean
  onAdd: (amount: number) => void
  onClear: () => void
  onDeal: () => void
  dealLabel: string
}

export function BetControls({ bet, chips, disabled, onAdd, onClear, onDeal, dealLabel }: Props) {
  const max = maxBet(chips)
  return (
    <div className={styles.controls}>
      <div className={styles.row} role="group" aria-label="Add chips to your bet">
        {CHIPS.map((value) => (
          <button
            key={value}
            className={`${styles.chip} ${styles[`chip${value}`]}`}
            disabled={disabled || bet + value > max}
            onClick={() => onAdd(value)}
          >
            {value}
          </button>
        ))}
      </div>
      <p className={styles.bet}>
        Bet: <strong>{bet}</strong> chips
      </p>
      <div className={styles.row}>
        <button className={styles.secondary} disabled={disabled || bet === 0} onClick={onClear}>
          Clear
        </button>
        <button className={styles.primary} disabled={disabled || bet < MIN_BET} onClick={onDeal}>
          {dealLabel}
        </button>
      </div>
    </div>
  )
}
