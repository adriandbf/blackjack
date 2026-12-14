import { useEffect, useState } from 'react'

type Health = 'checking' | 'UP' | 'DOWN'

export default function App() {
  const [health, setHealth] = useState<Health>('checking')

  useEffect(() => {
    fetch('/api/actuator/health')
      .then((res) => res.json())
      .then((body: { status?: string }) => setHealth(body.status === 'UP' ? 'UP' : 'DOWN'))
      .catch(() => setHealth('DOWN'))
  }, [])

  return (
    <main style={{ display: 'grid', placeItems: 'center', minHeight: '100vh', textAlign: 'center' }}>
      <div>
        <h1>Blackjack</h1>
        <p>Table coming soon.</p>
        <p>Server: {health}</p>
      </div>
    </main>
  )
}
