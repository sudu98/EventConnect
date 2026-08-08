import { Compass } from 'lucide-react'
import Button from '@/components/ui/Button'

export default function NotFound() {
  return (
    <div className="grid min-h-[70vh] place-items-center px-4">
      <div className="text-center">
        <span className="bg-brand-50 mx-auto grid size-14 place-items-center rounded-2xl">
          <Compass className="text-brand-600 size-7" aria-hidden="true" />
        </span>
        <p className="text-brand-600 mt-6 text-sm font-semibold">404</p>
        <h1 className="mt-1 text-2xl font-bold tracking-tight text-slate-900">Page not found</h1>
        <p className="mx-auto mt-2 max-w-sm text-sm text-slate-500">
          The page you are looking for does not exist or may have been moved.
        </p>
        <div className="mt-6 flex justify-center gap-2.5">
          <Button to="/">Go home</Button>
          <Button to="/events" variant="secondary">
            Browse events
          </Button>
        </div>
      </div>
    </div>
  )
}
