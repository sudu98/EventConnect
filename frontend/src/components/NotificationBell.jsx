import { useCallback, useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { Bell, CheckCheck } from 'lucide-react'
import { notificationApi } from '@/api'
import { useAuth } from '@/hooks/useAuth'
import { useAsync } from '@/hooks/useAsync'
import { useToast } from '@/hooks/useToast'
import { Spinner } from './ui/States'
import { subscribeToNotifications } from '@/lib/socket'
import { formatDateTime } from '@/lib/format'
import { ROLES } from '@/lib/constants'

/**
 * Attendee-only: the backend restricts GET /notifications/** to ROLE_ATTENDEE.
 */
export default function NotificationBell() {
  const { role, session } = useAuth()
  const toast = useToast()
  const [open, setOpen] = useState(false)
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(false)
  const panelRef = useRef(null)

  const userId = session?.userId
  const enabled = role === ROLES.ATTENDEE && Boolean(userId)

  // A failed count is not worth surfacing — fall back to zero and stay quiet.
  const loadCount = useCallback(
    () => (enabled ? notificationApi.unreadCount(userId).catch(() => 0) : Promise.resolve(0)),
    [enabled, userId],
  )
  const { data: unreadCount, setData: setUnreadCount } = useAsync(loadCount)
  const unread = Number(unreadCount) || 0

  useEffect(() => {
    const onClick = (e) => {
      if (panelRef.current && !panelRef.current.contains(e.target)) setOpen(false)
    }
    document.addEventListener('mousedown', onClick)
    return () => document.removeEventListener('mousedown', onClick)
  }, [])

  // Live push from the backend broker. The server sends a plain string, so the
  // entry below is a local stand-in until the panel is next fetched from the API.
  useEffect(() => {
    if (!enabled) return undefined

    return subscribeToNotifications(userId, (message) => {
      setUnreadCount((count) => (Number(count) || 0) + 1)
      setItems((prev) => [
        {
          id: `live-${Date.now()}`,
          subject: 'New notification',
          message,
          createdAt: new Date().toISOString(),
          status: 'PENDING',
        },
        ...prev,
      ])
      toast.info(message)
    })
  }, [enabled, userId, setUnreadCount, toast])

  if (!enabled) return null

  const toggle = async () => {
    const next = !open
    setOpen(next)
    if (!next) return

    setLoading(true)
    try {
      setItems((await notificationApi.byUser(userId, 0, 10)).content)
    } catch {
      setItems([])
    } finally {
      setLoading(false)
    }
  }

  const markAll = async () => {
    try {
      await notificationApi.markAllRead(userId)
      setUnreadCount(0)
      setItems((prev) => prev.map((n) => ({ ...n, status: 'READ' })))
    } catch {
      // Ignore — the badge refreshes on the next page load.
    }
  }

  return (
    <div className="relative" ref={panelRef}>
      <button
        type="button"
        onClick={toggle}
        className="relative rounded-lg p-2 text-slate-500 transition hover:bg-slate-100 hover:text-slate-800"
        aria-label={unread > 0 ? `Notifications, ${unread} unread` : 'Notifications'}
        aria-expanded={open}
      >
        <Bell className="size-5" />
        {unread > 0 && (
          <span className="bg-brand-600 absolute top-1 right-1 grid min-w-4 place-items-center rounded-full px-1 text-[10px] leading-4 font-semibold text-white">
            {unread > 9 ? '9+' : unread}
          </span>
        )}
      </button>

      {open && (
        <div className="animate-fade-in-up absolute right-0 mt-2 w-80 overflow-hidden rounded-xl bg-white shadow-lg ring-1 ring-slate-200">
          <div className="flex items-center justify-between border-b border-slate-100 px-4 py-3">
            <p className="text-sm font-semibold text-slate-900">Notifications</p>
            {unread > 0 && (
              <button
                type="button"
                onClick={markAll}
                className="text-brand-600 hover:text-brand-700 flex items-center gap-1 text-xs font-medium"
              >
                <CheckCheck className="size-3.5" aria-hidden="true" />
                Mark all read
              </button>
            )}
          </div>

          <div className="max-h-80 overflow-y-auto">
            {loading ? (
              <div className="grid place-items-center py-8">
                <Spinner className="size-5" />
              </div>
            ) : items.length === 0 ? (
              <p className="px-4 py-8 text-center text-sm text-slate-400">
                You have no notifications yet.
              </p>
            ) : (
              items.map((n) => (
                <div
                  key={n.id}
                  className={`border-b border-slate-50 px-4 py-3 last:border-0 ${
                    n.status !== 'READ' ? 'bg-brand-50/50' : ''
                  }`}
                >
                  <p className="text-sm font-medium text-slate-800">{n.subject ?? n.type}</p>
                  <p className="mt-0.5 line-clamp-2 text-xs text-slate-500">{n.message}</p>
                  <p className="mt-1 text-[11px] text-slate-400">{formatDateTime(n.createdAt)}</p>
                </div>
              ))
            )}
          </div>

          <Link
            to="/my/notifications"
            onClick={() => setOpen(false)}
            className="text-brand-600 hover:bg-brand-50 block border-t border-slate-100 px-4 py-2.5 text-center text-xs font-medium"
          >
            View all notifications
          </Link>
        </div>
      )}
    </div>
  )
}
