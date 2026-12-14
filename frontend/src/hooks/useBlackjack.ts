import { useCallback, useEffect, useRef, useState } from 'react'
import { api, ApiError } from '../api/client'
import type { Action, PlayerDto, RoundDto } from '../api/types'

const PLAYER_KEY = 'blackjack.playerId'
export const MIN_BET = 10
export const MAX_BET = 500

/** Largest legal bet for these chips (0 when even the minimum isn't affordable). */
export const maxBet = (chips: number): number => {
  const max = Math.min(MAX_BET, Math.floor(chips / MIN_BET) * MIN_BET)
  return max >= MIN_BET ? max : 0
}

/** Keeps a kept bet legal after chips change, so "Deal again" never sends a bet the server rejects. */
export const clampBet = (bet: number, chips: number): number => Math.min(bet, maxBet(chips))

/** Stored player if it still exists (404 after a DB reset → quietly create a new one). */
async function loadOrCreatePlayer(): Promise<PlayerDto> {
  const storedId = localStorage.getItem(PLAYER_KEY)
  if (storedId) {
    try {
      return await api.getPlayer(storedId)
    } catch (e) {
      if (!(e instanceof ApiError && (e.status === 404 || e.status === 400))) throw e
    }
  }
  const player = await api.createPlayer()
  localStorage.setItem(PLAYER_KEY, player.id)
  return player
}

export function useBlackjack() {
  const [player, setPlayer] = useState<PlayerDto | null>(null)
  const [round, setRound] = useState<RoundDto | null>(null)
  const [bet, setBet] = useState(0)
  const [pending, setPending] = useState(false)
  const [message, setMessage] = useState<string | null>(null)
  const started = useRef(false)

  const bootstrap = useCallback(async () => {
    const p = await loadOrCreatePlayer()
    setPlayer(p)
    setRound(await api.activeRound(p.id)) // resume after a refresh
    return p
  }, [])

  /** Runs one request: disables controls while pending and turns errors into friendly messages. */
  const run = useCallback(
    async (work: () => Promise<void>) => {
      setPending(true)
      setMessage(null)
      try {
        await work()
      } catch (e) {
        if (e instanceof ApiError && e.status === 409 && player) {
          // Stale version, round already in progress, or an illegal action: resync with the server.
          setMessage("The game was out of date, so it's been refreshed.")
          setRound((await api.activeRound(player.id)) ?? null)
          setPlayer(await api.getPlayer(player.id))
        } else if (e instanceof ApiError && e.status === 404) {
          setMessage('Your session was reset, so a new player was created.')
          localStorage.removeItem(PLAYER_KEY)
          await bootstrap()
        } else if (e instanceof ApiError && e.status === 422) {
          setMessage(e.message)
        } else if (e instanceof ApiError && e.status === 0) {
          setMessage(e.message)
        } else {
          setMessage('Something went wrong. Try again.')
        }
      } finally {
        setPending(false)
      }
    },
    [player, bootstrap],
  )

  useEffect(() => {
    if (started.current) return // StrictMode runs effects twice in dev; don't create two players
    started.current = true
    setPending(true)
    bootstrap()
      .catch(() => setMessage("Can't reach the table. Refresh to try again."))
      .finally(() => setPending(false))
  }, [bootstrap])

  /** After a round settles: refresh stats and make sure the kept bet is still affordable. */
  const afterRound = useCallback(async (r: RoundDto, playerId: string) => {
    if (r.status !== 'SETTLED') {
      setPlayer((p) => (p ? { ...p, chips: r.chips } : p))
      return
    }
    setBet((b) => clampBet(b, r.chips))
    setPlayer(await api.getPlayer(playerId))
  }, [])

  const deal = () =>
    run(async () => {
      if (!player || bet < MIN_BET) return
      const r = await api.deal(player.id, bet)
      setRound(r)
      await afterRound(r, player.id)
    })

  const act = (action: Action) =>
    run(async () => {
      if (!player || !round) return
      const r = await api.act(player.id, round.id, action, round.version)
      setRound(r)
      await afterRound(r, player.id)
    })

  const refill = () =>
    run(async () => {
      if (!player) return
      const p = await api.refill(player.id)
      setPlayer(p)
      setBet((b) => clampBet(b, p.chips))
    })

  const addToBet = (amount: number) =>
    setBet((b) => (player && b + amount <= maxBet(player.chips) ? b + amount : b))
  const clearBet = () => setBet(0)

  return { player, round, bet, pending, message, deal, act, refill, addToBet, clearBet }
}
