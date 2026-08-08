import { useEffect, useState } from 'react'
import QRCode from 'qrcode'

/**
 * Renders the ticket QR client-side from the same payload the backend encodes
 * into the emailed PDF, so the two codes are interchangeable at the door.
 *
 * `label` exists because the payload is now a multi-line block — putting it in
 * alt text verbatim would read terribly to a screen reader.
 */
export default function QrCode({ value, size = 160, label, className = '' }) {
  const [src, setSrc] = useState(null)

  useEffect(() => {
    if (!value) return
    let active = true
    QRCode.toDataURL(String(value), {
      width: size * 2,
      margin: 1,
      color: { dark: '#0f172a', light: '#ffffff' },
    })
      .then((url) => active && setSrc(url))
      .catch(() => active && setSrc(null))
    return () => {
      active = false
    }
  }, [value, size])

  if (!src) {
    return (
      <div
        className={`animate-pulse rounded-lg bg-slate-100 ${className}`}
        style={{ width: size, height: size }}
        aria-hidden="true"
      />
    )
  }

  return (
    <img
      src={src}
      alt={label ? `QR code for ticket ${label}` : 'Ticket QR code'}
      width={size}
      height={size}
      className={`rounded-lg ${className}`}
    />
  )
}
