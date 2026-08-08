import { useState } from 'react'
import { Star } from 'lucide-react'

const SIZES = { sm: 'size-4', md: 'size-5', lg: 'size-7' }

/**
 * Five-star control, read-only by default.
 *
 * <p>Pass `onChange` to make it interactive. Hovering previews the score so the
 * click that follows is never a surprise; the preview is dropped on mouse-out
 * so the committed value is always what is shown at rest.
 */
export default function StarRating({
  value = 0,
  onChange,
  size = 'md',
  disabled = false,
  label,
  className = '',
}) {
  const [hovered, setHovered] = useState(0)
  const interactive = Boolean(onChange) && !disabled
  const shown = hovered || value

  return (
    <div className={`flex items-center gap-1 ${className}`} role={interactive ? 'radiogroup' : 'img'}
         aria-label={label ?? `${value} out of 5`}>
      {[1, 2, 3, 4, 5].map((star) => {
        const filled = star <= shown
        const icon = (
          <Star
            className={`${SIZES[size] ?? SIZES.md} transition ${
              filled ? 'fill-amber-400 text-amber-400' : 'text-slate-300'
            }`}
            aria-hidden="true"
          />
        )

        if (!interactive) return <span key={star}>{icon}</span>

        return (
          <button
            key={star}
            type="button"
            role="radio"
            aria-checked={value === star}
            aria-label={`${star} star${star === 1 ? '' : 's'}`}
            className="rounded transition hover:scale-110 focus:ring-2 focus:ring-brand-500 focus:outline-none"
            onMouseEnter={() => setHovered(star)}
            onMouseLeave={() => setHovered(0)}
            onClick={() => onChange(star)}
          >
            {icon}
          </button>
        )
      })}
    </div>
  )
}
