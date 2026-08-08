import { ChevronLeft, ChevronRight } from 'lucide-react'
import Button from './Button'

/** Wraps a table so wide content scrolls inside the card, not the page. */
export function TableWrap({ children, className = '' }) {
  return (
    <div className={`overflow-x-auto ${className}`}>
      <table className="w-full min-w-[640px] text-left text-sm">{children}</table>
    </div>
  )
}

export function Th({ children, className = '' }) {
  return (
    <th
      scope="col"
      className={`border-b border-slate-200 bg-slate-50 px-4 py-3 text-xs font-semibold tracking-wide text-slate-500 uppercase ${className}`}
    >
      {children}
    </th>
  )
}

export function Td({ children, className = '' }) {
  return (
    <td className={`border-b border-slate-100 px-4 py-3 text-slate-700 ${className}`}>{children}</td>
  )
}

export function Pagination({ page, totalPages, totalElements, onChange, className = '' }) {
  if (!totalPages || totalPages <= 1) return null
  return (
    <div className={`flex items-center justify-between gap-3 px-4 py-3 ${className}`}>
      <p className="text-xs text-slate-500">
        Page {page + 1} of {totalPages}
        {totalElements != null && ` · ${totalElements} total`}
      </p>
      <div className="flex gap-2">
        <Button
          variant="secondary"
          size="sm"
          onClick={() => onChange(page - 1)}
          disabled={page <= 0}
          aria-label="Previous page"
        >
          <ChevronLeft className="size-4" />
          Prev
        </Button>
        <Button
          variant="secondary"
          size="sm"
          onClick={() => onChange(page + 1)}
          disabled={page >= totalPages - 1}
          aria-label="Next page"
        >
          Next
          <ChevronRight className="size-4" />
        </Button>
      </div>
    </div>
  )
}
