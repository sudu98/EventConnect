import { STATUS_TONE } from '@/lib/constants'
import { titleCase } from '@/lib/format'

const TONES = {
  green: 'bg-emerald-50 text-emerald-700 ring-emerald-200',
  amber: 'bg-amber-50 text-amber-700 ring-amber-200',
  red: 'bg-red-50 text-red-700 ring-red-200',
  brand: 'bg-brand-50 text-brand-700 ring-brand-200',
  slate: 'bg-slate-100 text-slate-600 ring-slate-200',
}

export default function Badge({ children, tone, className = '' }) {
  const resolved = tone ?? STATUS_TONE[children] ?? 'slate'
  return (
    <span
      className={`inline-flex items-center rounded-full px-2 py-0.5 text-xs font-medium ring-1 ring-inset whitespace-nowrap ${TONES[resolved] ?? TONES.slate} ${className}`}
    >
      {typeof children === 'string' ? titleCase(children) : children}
    </span>
  )
}
