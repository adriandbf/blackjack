import styles from './Controls.module.css'

export function RefillPrompt({ disabled, onRefill }: { disabled: boolean; onRefill: () => void }) {
  return (
    <div className={styles.controls}>
      <p className={styles.bet}>You're out of chips for now.</p>
      <button className={styles.primary} disabled={disabled} onClick={onRefill}>
        Refill to 1,000 chips
      </button>
    </div>
  )
}
