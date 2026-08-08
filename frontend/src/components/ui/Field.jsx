import { useId } from 'react'

const CONTROL =
  'w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 shadow-xs transition placeholder:text-slate-400 focus:border-brand-500 focus:ring-2 focus:ring-brand-100 disabled:bg-slate-50 disabled:text-slate-500'

function Wrapper({ id, label, hint, error, required, children }) {
  return (
    <div className="space-y-1.5">
      {label && (
        <label htmlFor={id} className="block text-sm font-medium text-slate-700">
          {label}
          {required && <span className="ml-0.5 text-red-500">*</span>}
        </label>
      )}
      {children}
      {error ? (
        <p className="text-xs text-red-600">{error}</p>
      ) : (
        hint && <p className="text-xs text-slate-500">{hint}</p>
      )}
    </div>
  )
}

export function Input({ label, hint, error, className = '', ...props }) {
  const id = useId()
  return (
    <Wrapper id={id} label={label} hint={hint} error={error} required={props.required}>
      <input
        id={id}
        className={`${CONTROL} ${error ? 'border-red-400' : ''} ${className}`}
        aria-invalid={Boolean(error)}
        {...props}
      />
    </Wrapper>
  )
}

export function Textarea({ label, hint, error, rows = 4, className = '', ...props }) {
  const id = useId()
  return (
    <Wrapper id={id} label={label} hint={hint} error={error} required={props.required}>
      <textarea
        id={id}
        rows={rows}
        className={`${CONTROL} resize-y ${error ? 'border-red-400' : ''} ${className}`}
        aria-invalid={Boolean(error)}
        {...props}
      />
    </Wrapper>
  )
}

export function Select({ label, hint, error, options = [], placeholder, className = '', ...props }) {
  const id = useId()
  return (
    <Wrapper id={id} label={label} hint={hint} error={error} required={props.required}>
      <select
        id={id}
        className={`${CONTROL} ${error ? 'border-red-400' : ''} ${className}`}
        aria-invalid={Boolean(error)}
        {...props}
      >
        {placeholder && <option value="">{placeholder}</option>}
        {options.map((opt) => {
          const value = typeof opt === 'string' ? opt : opt.value
          const text = typeof opt === 'string' ? opt : opt.label
          return (
            <option key={value} value={value}>
              {text}
            </option>
          )
        })}
      </select>
    </Wrapper>
  )
}

export function FileInput({ label, hint, error, onFile, accept = 'image/*', ...props }) {
  const id = useId()
  return (
    <Wrapper id={id} label={label} hint={hint} error={error} required={props.required}>
      <input
        id={id}
        type="file"
        accept={accept}
        onChange={(e) => onFile?.(e.target.files?.[0] ?? null)}
        className="w-full cursor-pointer rounded-lg border border-slate-300 bg-white text-sm text-slate-600 shadow-xs file:mr-3 file:cursor-pointer file:rounded-l-lg file:border-0 file:bg-slate-100 file:px-3 file:py-2 file:text-sm file:font-medium file:text-slate-700 hover:file:bg-slate-200"
        {...props}
      />
    </Wrapper>
  )
}
