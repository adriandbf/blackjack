import type { PlayerDto } from '../api/types'
import styles from './StatsBar.module.css'

export function StatsBar({ player }: { player: PlayerDto | null }) {
  const { handsPlayed = 0, wins = 0 } = player?.stats ?? {}
  const winRate = handsPlayed > 0 ? `${Math.round((wins / handsPlayed) * 100)}%` : '–'
  return (
    <dl className={styles.stats}>
      <div>
        <dt>Chips</dt>
        <dd>{player ? player.chips.toLocaleString() : '…'}</dd>
      </div>
      <div>
        <dt>Hands</dt>
        <dd>{handsPlayed}</dd>
      </div>
      <div>
        <dt>Win rate</dt>
        <dd>{winRate}</dd>
      </div>
    </dl>
  )
}
