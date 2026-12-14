import type { Action } from '../api/types'
import styles from './Controls.module.css'

const ACTIONS: { action: Action; label: string }[] = [
  { action: 'HIT', label: 'Hit' },
  { action: 'STAND', label: 'Stand' },
  { action: 'DOUBLE', label: 'Double' },
]

interface Props {
  allowed: Action[]
  disabled: boolean
  onAction: (action: Action) => void
}

/** Only the actions the server allows are enabled. */
export function ActionBar({ allowed, disabled, onAction }: Props) {
  return (
    <div className={styles.controls}>
      <div className={styles.row} role="group" aria-label="Your move">
        {ACTIONS.map(({ action, label }) => (
          <button
            key={action}
            className={action === 'STAND' ? styles.primary : styles.secondary}
            disabled={disabled || !allowed.includes(action)}
            onClick={() => onAction(action)}
          >
            {label}
          </button>
        ))}
      </div>
    </div>
  )
}
