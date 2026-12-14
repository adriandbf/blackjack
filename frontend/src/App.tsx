import { ActionBar } from './components/ActionBar'
import { BetControls } from './components/BetControls'
import { RefillPrompt } from './components/RefillPrompt'
import { ResultBanner } from './components/ResultBanner'
import { StatsBar } from './components/StatsBar'
import { Table } from './components/Table'
import { useBlackjack } from './hooks/useBlackjack'
import styles from './App.module.css'

export default function App() {
  const game = useBlackjack()
  const { player, round, pending } = game
  const playing = round?.status === 'PLAYER_TURN'

  return (
    <main className={styles.app}>
      <header className={styles.header}>
        <h1 className={styles.title}>Blackjack</h1>
        <StatsBar player={player} />
      </header>

      {/* Keyed by round: card positions stay stable within a round, and a new round starts fresh. */}
      <Table key={round?.id ?? 'empty'} round={round} />

      <ResultBanner round={round} />

      <p className={styles.message} role="status">
        {game.message}
      </p>

      {player &&
        (playing ? (
          <ActionBar allowed={round.allowedActions} disabled={pending} onAction={game.act} />
        ) : player.canRefill ? (
          <RefillPrompt disabled={pending} onRefill={game.refill} />
        ) : (
          <BetControls
            bet={game.bet}
            chips={player.chips}
            disabled={pending}
            onAdd={game.addToBet}
            onClear={game.clearBet}
            onDeal={game.deal}
            dealLabel={round ? 'Deal again' : 'Deal'}
          />
        ))}

      <footer className={styles.footer}>Play chips only. No real money, ever.</footer>
    </main>
  )
}
