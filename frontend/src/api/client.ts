import type { Action, PlayerDto, RoundDto } from './types'

/** An HTTP error with the server's ProblemDetail message, when there is one. */
export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

async function send(method: string, path: string, body?: unknown): Promise<Response> {
  let res: Response
  try {
    res = await fetch(`/api${path}`, {
      method,
      headers: body === undefined ? undefined : { 'Content-Type': 'application/json' },
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, "Can't reach the table. Check your connection.")
  }
  if (!res.ok) {
    let detail: string | undefined
    try {
      detail = ((await res.json()) as { detail?: string }).detail
    } catch {
      // not a ProblemDetail body
    }
    throw new ApiError(res.status, detail ?? res.statusText)
  }
  return res
}

const json = async <T>(method: string, path: string, body?: unknown): Promise<T> =>
  (await send(method, path, body)).json() as Promise<T>

export const api = {
  createPlayer: () => json<PlayerDto>('POST', '/players'),
  getPlayer: (id: string) => json<PlayerDto>('GET', `/players/${id}`),
  refill: (id: string) => json<PlayerDto>('POST', `/players/${id}/refill`),
  deal: (id: string, bet: number) => json<RoundDto>('POST', `/players/${id}/rounds`, { bet }),
  act: (id: string, roundId: string, action: Action, expectedVersion: number) =>
    json<RoundDto>('POST', `/players/${id}/rounds/${roundId}/actions`, { action, expectedVersion }),
  /** The in-progress round, or null (204) when there is none. */
  activeRound: async (id: string): Promise<RoundDto | null> => {
    const res = await send('GET', `/players/${id}/rounds/active`)
    return res.status === 204 ? null : ((await res.json()) as RoundDto)
  },
}
