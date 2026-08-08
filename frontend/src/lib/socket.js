import { Client } from '@stomp/stompjs'
import { TOKEN_KEY } from './apiClient'

/**
 * The WebSocket handshake cannot carry an Authorization header, so the backend
 * authenticates the STOMP CONNECT frame instead — see
 * WebSocketAuthChannelInterceptor. In dev the URL is same-origin and Vite
 * proxies /ws through to :8080.
 */
function brokerUrl() {
  const base = import.meta.env.VITE_API_BASE_URL
  if (base) return `${base.replace(/^http/, 'ws')}/ws`

  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
  return `${protocol}//${window.location.host}/ws`
}

/**
 * Subscribes to one user's notification topic.
 *
 * Returns a disposer; calling it tears the connection down. Safe to call with a
 * missing userId or token — it becomes a no-op rather than throwing.
 */
export function subscribeToNotifications(userId, onMessage) {
  if (!userId || !localStorage.getItem(TOKEN_KEY)) return () => {}

  const client = new Client({
    brokerURL: brokerUrl(),
    reconnectDelay: 5000,
    // Re-read the token on every attempt: an access token that rotated while we
    // were disconnected would otherwise reconnect with a dead credential.
    beforeConnect: () => {
      client.connectHeaders = { Authorization: `Bearer ${localStorage.getItem(TOKEN_KEY)}` }
    },
    onConnect: () => {
      client.subscribe(`/topic/notifications/${userId}`, (frame) => {
        // The backend publishes a plain string body, not JSON.
        onMessage(frame.body)
      })
    },
    onStompError: (frame) => {
      // Most often a rejected CONNECT (expired token) — the reconnect loop will
      // retry with a fresh one once the API refreshes it.
      console.warn('STOMP error:', frame.headers?.message ?? frame.body)
    },
  })

  client.activate()

  return () => {
    client.deactivate().catch(() => {})
  }
}
