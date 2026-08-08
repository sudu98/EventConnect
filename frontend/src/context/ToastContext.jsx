import { useCallback, useMemo, useState } from 'react'
import { AlertTriangle, CheckCircle2, Info, X } from 'lucide-react'
import { ToastContext } from './toastContextObject'

const TONES = {
  success: { icon: CheckCircle2, ring: 'ring-emerald-200', accent: 'text-emerald-600' },
  error: { icon: AlertTriangle, ring: 'ring-red-200', accent: 'text-red-600' },
  info: { icon: Info, ring: 'ring-brand-200', accent: 'text-brand-600' },
}

let seq = 0

export function ToastProvider({ children }) {
  const [toasts, setToasts] = useState([])

  const dismiss = useCallback((id) => {
    setToasts((prev) => prev.filter((t) => t.id !== id))
  }, [])

  const push = useCallback(
    (message, tone = 'info') => {
      seq += 1
      const id = seq
      setToasts((prev) => [...prev, { id, message, tone }])
      setTimeout(() => dismiss(id), 5000)
    },
    [dismiss],
  )

  const value = useMemo(
    () => ({
      toast: push,
      success: (m) => push(m, 'success'),
      error: (m) => push(m, 'error'),
      info: (m) => push(m, 'info'),
    }),
    [push],
  )

  return (
    <ToastContext.Provider value={value}>
      {children}
      <div className="pointer-events-none fixed inset-x-0 bottom-0 z-100 flex flex-col items-center gap-2 p-4 sm:items-end">
        {toasts.map(({ id, message, tone }) => {
          const { icon: Icon, ring, accent } = TONES[tone] ?? TONES.info
          return (
            <div
              key={id}
              role="status"
              className={`animate-fade-in-up pointer-events-auto flex w-full max-w-sm items-start gap-3 rounded-xl bg-white p-3.5 shadow-lg ring-1 ${ring}`}
            >
              <Icon className={`mt-0.5 size-5 shrink-0 ${accent}`} aria-hidden="true" />
              <p className="flex-1 text-sm leading-snug text-slate-700">{message}</p>
              <button
                type="button"
                onClick={() => dismiss(id)}
                className="rounded p-0.5 text-slate-400 transition hover:text-slate-700"
                aria-label="Dismiss notification"
              >
                <X className="size-4" />
              </button>
            </div>
          )
        })}
      </div>
    </ToastContext.Provider>
  )
}
