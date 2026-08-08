import { Skeleton } from './ui/States'

export default function StatCard({ icon: Icon, label, value, hint, loading = false, tone = 'brand' }) {
  const tones = {
    brand: 'bg-brand-50 text-brand-600',
    green: 'bg-emerald-50 text-emerald-600',
    amber: 'bg-amber-50 text-amber-600',
    slate: 'bg-slate-100 text-slate-600',
  }

  return (
    <div className="rounded-xl bg-white p-4 ring-1 ring-slate-200">
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <p className="text-xs font-medium tracking-wide text-slate-500 uppercase">{label}</p>
          {loading ? (
            <Skeleton className="mt-2 h-7 w-16" />
          ) : (
            <p className="mt-1 text-2xl font-bold tracking-tight text-slate-900">{value}</p>
          )}
          {hint && <p className="mt-0.5 text-xs text-slate-400">{hint}</p>}
        </div>
        {Icon && (
          <span className={`grid size-10 shrink-0 place-items-center rounded-lg ${tones[tone]}`}>
            <Icon className="size-5" aria-hidden="true" />
          </span>
        )}
      </div>
    </div>
  )
}
