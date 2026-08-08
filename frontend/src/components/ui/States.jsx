import { AlertCircle, Inbox, Loader2 } from 'lucide-react'
import Button from './Button'

export function Spinner({ className = 'size-6' }) {
  return <Loader2 className={`animate-spin text-brand-600 ${className}`} aria-hidden="true" />
}

export function LoadingState({ label = 'Loading…', className = '' }) {
  return (
    <div
      className={`flex flex-col items-center justify-center gap-3 py-16 text-slate-500 ${className}`}
      role="status"
    >
      <Spinner className="size-7" />
      <p className="text-sm">{label}</p>
    </div>
  )
}

export function ErrorState({ error, onRetry, className = '' }) {
  return (
    <div
      className={`flex flex-col items-center justify-center gap-3 rounded-xl bg-red-50 px-6 py-12 text-center ring-1 ring-red-100 ${className}`}
    >
      <AlertCircle className="size-7 text-red-500" aria-hidden="true" />
      <div>
        <p className="font-medium text-red-800">Something went wrong</p>
        <p className="mt-1 max-w-md text-sm text-red-700">
          {error?.message ?? 'Please try again in a moment.'}
        </p>
      </div>
      {onRetry && (
        <Button variant="secondary" size="sm" onClick={onRetry}>
          Try again
        </Button>
      )}
    </div>
  )
}

export function EmptyState({ icon: Icon = Inbox, title, description, action, className = '' }) {
  return (
    <div
      className={`flex flex-col items-center justify-center gap-3 rounded-xl border border-dashed border-slate-300 px-6 py-14 text-center ${className}`}
    >
      <span className="grid size-11 place-items-center rounded-full bg-slate-100">
        <Icon className="size-5 text-slate-400" aria-hidden="true" />
      </span>
      <div>
        <p className="font-medium text-slate-800">{title}</p>
        {description && <p className="mt-1 max-w-sm text-sm text-slate-500">{description}</p>}
      </div>
      {action}
    </div>
  )
}

/** Grey placeholder used while cards and rows load. */
export function Skeleton({ className = '' }) {
  return <div className={`animate-pulse rounded-md bg-slate-200 ${className}`} />
}
