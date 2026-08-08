import { useCallback, useEffect, useRef, useState } from 'react'

const INITIAL = { data: null, error: null, loading: true }

/**
 * Runs `fn` on mount and again whenever its identity changes, tracking
 * loading/error state and dropping results from calls that a newer one
 * superseded.
 *
 * `fn` must be stable — wrap it in useCallback with whatever it reads.
 */
export function useAsync(fn) {
  const [state, setState] = useState(INITIAL)
  const runId = useRef(0)

  // Every setState here happens after an await, so an auto-refetch never
  // triggers a synchronous cascading render.
  const execute = useCallback(async () => {
    const id = ++runId.current
    try {
      const result = await fn()
      if (id === runId.current) setState({ data: result, error: null, loading: false })
      return result
    } catch (err) {
      if (id === runId.current) setState({ data: null, error: err, loading: false })
      return null
    }
  }, [fn])

  // react-hooks/set-state-in-effect flags any effect that transitively reaches
  // setState, which covers every fetch-on-mount. There is no framework loader
  // here to move this into, and the writes above are all post-await, so the
  // cascading-render concern the rule guards against does not apply.
  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect
    execute()
  }, [execute])

  // Called from event handlers, so flipping to the loading state up front is fine.
  const reload = useCallback(() => {
    setState((prev) => ({ ...prev, loading: true, error: null }))
    return execute()
  }, [execute])

  const setData = useCallback((data) => setState((prev) => ({ ...prev, data })), [])

  return { ...state, reload, setData }
}
