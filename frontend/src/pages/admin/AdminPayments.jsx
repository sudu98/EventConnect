import { useCallback, useMemo, useState } from 'react'
import { CreditCard, Search } from 'lucide-react'
import { PageHeader } from '@/layouts/DashboardLayout'
import Badge from '@/components/ui/Badge'
import Card from '@/components/ui/Card'
import StatCard from '@/components/StatCard'
import { EmptyState, ErrorState, LoadingState } from '@/components/ui/States'
import { Pagination, TableWrap, Td, Th } from '@/components/ui/Table'
import { paymentApi } from '@/api'
import { useAsync } from '@/hooks/useAsync'
import { PAYMENT_STATUS } from '@/lib/constants'
import { formatMoney, titleCase } from '@/lib/format'

export default function AdminPayments() {
  const [page, setPage] = useState(0)
  const [query, setQuery] = useState('')
  const [statusFilter, setStatusFilter] = useState('')

  const load = useCallback(() => paymentApi.list(page, 20), [page])
  const { data, loading, error, reload } = useAsync(load)

  const rows = useMemo(() => {
    let list = data?.content ?? []
    if (statusFilter) list = list.filter((p) => p.paymentStatus === statusFilter)
    if (query.trim()) {
      const q = query.toLowerCase()
      list = list.filter((p) =>
        `${p.transactionUuid} ${p.referenceCode} ${p.esewaBookingId} ${p.bookingId}`
          .toLowerCase()
          .includes(q),
      )
    }
    return list
  }, [data, statusFilter, query])

  const totals = useMemo(() => {
    const all = data?.content ?? []
    const success = all.filter((p) => p.paymentStatus === 'SUCCESS')
    return {
      collected: success.reduce((s, p) => s + Number(p.amount ?? 0), 0),
      successCount: success.length,
      failedCount: all.filter((p) => ['FAILED', 'CANCELED'].includes(p.paymentStatus)).length,
    }
  }, [data])

  if (loading) return <LoadingState label="Loading payments…" />

  return (
    <>
      <PageHeader
        title="Payments"
        description="Every transaction processed through the eSewa gateway."
      />

      <div className="grid gap-4 sm:grid-cols-3">
        <StatCard
          label="Collected (this page)"
          value={formatMoney(totals.collected)}
          tone="green"
        />
        <StatCard label="Successful" value={totals.successCount} tone="green" />
        <StatCard label="Failed / cancelled" value={totals.failedCount} tone="amber" />
      </div>

      <div className="mt-5 mb-5 flex flex-wrap gap-3">
        <div className="relative min-w-56 flex-1">
          <Search
            className="pointer-events-none absolute top-1/2 left-3 size-4.5 -translate-y-1/2 text-slate-400"
            aria-hidden="true"
          />
          <input
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search by transaction, reference or booking id…"
            aria-label="Search payments"
            className="focus:border-brand-500 focus:ring-brand-100 h-10 w-full rounded-lg border border-slate-300 pr-3 pl-10 text-sm focus:ring-2"
          />
        </div>
        <select
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
          aria-label="Filter by payment status"
          className="h-10 rounded-lg border border-slate-300 bg-white px-3 text-sm text-slate-700"
        >
          <option value="">All statuses</option>
          {PAYMENT_STATUS.map((s) => (
            <option key={s} value={s}>
              {titleCase(s)}
            </option>
          ))}
        </select>
      </div>

      {error ? (
        <ErrorState error={error} onRetry={reload} />
      ) : rows.length === 0 ? (
        <EmptyState
          icon={CreditCard}
          title="No payments found"
          description="Transactions appear here once attendees start paying for bookings."
        />
      ) : (
        <Card className="overflow-hidden">
          <TableWrap>
            <thead>
              <tr>
                <Th>Transaction</Th>
                <Th>Booking</Th>
                <Th>Provider</Th>
                <Th>Amount</Th>
                <Th>Reference</Th>
                <Th>Payment</Th>
                <Th>Booking status</Th>
              </tr>
            </thead>
            <tbody>
              {rows.map((p) => (
                <tr key={p.id} className="hover:bg-slate-50">
                  <Td className="max-w-40 truncate font-mono text-xs">{p.transactionUuid}</Td>
                  <Td className="font-medium">#{p.bookingId}</Td>
                  <Td className="text-xs">
                    {p.provider}
                    <span className="block text-slate-400">{titleCase(p.method)}</span>
                  </Td>
                  <Td className="whitespace-nowrap">{formatMoney(p.amount)}</Td>
                  <Td className="font-mono text-xs">{p.referenceCode ?? '—'}</Td>
                  <Td>
                    <Badge>{p.paymentStatus}</Badge>
                  </Td>
                  <Td>{p.bookingStatus ? <Badge>{p.bookingStatus}</Badge> : '—'}</Td>
                </tr>
              ))}
            </tbody>
          </TableWrap>
          <Pagination
            page={data.page}
            totalPages={data.totalPages}
            totalElements={data.totalElements}
            onChange={setPage}
          />
        </Card>
      )}
    </>
  )
}
