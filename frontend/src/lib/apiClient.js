import axios from 'axios'

export const TOKEN_KEY = 'ec.token'
export const SESSION_KEY = 'ec.session'
export const REFRESH_KEY = 'ec.refresh'

// Empty base in dev → requests go to /api/... and Vite proxies them to :8080
const BASE_URL = `${import.meta.env.VITE_API_BASE_URL ?? ''}/api/v1`

const api = axios.create({
  baseURL: BASE_URL,
  headers: { Accept: 'application/json' },
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

/**
 * Raised for every failed call so pages have one error shape to render.
 * `status` is 0 when the backend could not be reached at all.
 */
export class ApiError extends Error {
  constructor(message, status, fieldErrors) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

/**
 * The backend wraps most responses in ApiResponse<T> — serialized as
 * `{ success, data, error }`. A few handlers (delete-user, admin update-user,
 * organizer deactivate) return the payload bare, so unwrap defensively.
 */
function unwrap(body) {
  if (body && typeof body === 'object' && 'success' in body) {
    return body.data ?? body.payLoad ?? null
  }
  return body
}

/** Normalizes PageModel<T> and Spring's Page<T> into one shape. */
export function toPage(raw) {
  if (!raw) return { content: [], page: 0, size: 0, totalElements: 0, totalPages: 0, last: true }
  return {
    content: raw.content ?? [],
    page: raw.page ?? raw.number ?? 0,
    size: raw.size ?? raw.content?.length ?? 0,
    totalElements: raw.totalElements ?? raw.content?.length ?? 0,
    totalPages: raw.totalPages ?? 1,
    last: raw.last ?? true,
  }
}

function toApiError(err) {
  if (!err.response) {
    return new ApiError(
      'Cannot reach the server. Make sure the backend is running on port 8080.',
      0,
    )
  }

  const { status, data } = err.response

  // GlobalExceptionHandler shape: { success:false, error:{ statusCode, error, message } }
  let message = data?.error?.message || data?.message || data?.error

  // Bean-validation failures come back as a field → message map
  let fieldErrors
  if (data && typeof data === 'object' && !data.error && !data.message) {
    const entries = Object.entries(data).filter(([, v]) => typeof v === 'string')
    if (entries.length) {
      fieldErrors = Object.fromEntries(entries)
      message = entries.map(([, v]) => v).join(' ')
    }
  }

  if (status === 401) message ||= 'Your session has expired. Please sign in again.'
  if (status === 403) message ||= 'You do not have permission to do that.'

  // A dev-proxy 502 or a restarting server returns HTML, not our ApiResponse
  // shape, so the generic fallback would otherwise hide what actually happened.
  // Only applies when nothing structured came back — the backend also uses 503
  // for deliberate, actionable messages (an unconfigured AI assistant, say),
  // and overwriting those tells the user to retry something that cannot succeed.
  if ((status === 502 || status === 503 || status === 504) && !message) {
    message = 'The server is unavailable or restarting. Please try again in a moment.'
  }

  return new ApiError(message || 'Something went wrong. Please try again.', status, fieldErrors)
}

/**
 * Turns a failed file download back into a readable error.
 *
 * With `responseType: 'blob'`, axios wraps *every* body in a Blob — including
 * the JSON error envelope. `toApiError` would then find no message and fall
 * back to "Something went wrong", which is what makes a broken download so
 * hard to diagnose. Reading the blob back into an object restores the real
 * server message.
 */
async function unpackBlobError(err) {
  const data = err.response?.data
  if (typeof Blob === 'undefined' || !(data instanceof Blob)) return
  try {
    const text = await data.text()
    err.response.data = JSON.parse(text)
  } catch {
    // Genuinely not JSON (an HTML error page, say) — leave it for the
    // status-code fallbacks in toApiError.
    err.response.data = undefined
  }
}

function clearSession() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(SESSION_KEY)
  localStorage.removeItem(REFRESH_KEY)
}

/**
 * Trades the stored refresh token for a new access token.
 *
 * Deliberately uses a bare axios call rather than `api` — going through the
 * instance would re-enter the interceptor below and recurse on failure.
 */
async function requestNewAccessToken() {
  const refreshToken = localStorage.getItem(REFRESH_KEY)
  if (!refreshToken) return null

  const { data } = await axios.post(`${BASE_URL}/auth/refresh`, { refreshToken })
  const auth = unwrap(data)
  if (!auth?.accessToken) return null

  // The backend rotates on every redeem, so the old refresh token is now dead.
  localStorage.setItem(TOKEN_KEY, auth.accessToken)
  localStorage.setItem(REFRESH_KEY, auth.refreshToken)
  window.dispatchEvent(new CustomEvent('ec:refreshed', { detail: auth }))
  return auth
}

// Several requests can 401 at once when a token expires mid-page. They all wait
// on the same refresh rather than each burning a rotation of their own.
let inFlightRefresh = null

function refreshOnce() {
  inFlightRefresh ??= requestNewAccessToken().finally(() => {
    inFlightRefresh = null
  })
  return inFlightRefresh
}

api.interceptors.response.use(
  (res) => res,
  async (err) => {
    const original = err.config
    const isRetryable =
      err.response?.status === 401 &&
      original &&
      !original._retried &&
      // /auth/* 401s are bad credentials or a spent refresh token, not staleness.
      !original.url?.startsWith('/auth/')

    if (isRetryable) {
      original._retried = true
      try {
        const auth = await refreshOnce()
        if (auth) {
          original.headers = { ...original.headers, Authorization: `Bearer ${auth.accessToken}` }
          return api(original)
        }
      } catch {
        // Refresh itself failed — fall through to the sign-out below.
      }
    }

    // Either there was nothing to refresh with, or the refresh token is spent.
    // Drop everything so the UI falls back to the signed-out state.
    if (err.response?.status === 401) {
      clearSession()
      window.dispatchEvent(new Event('ec:unauthorized'))
    }
    await unpackBlobError(err)
    return Promise.reject(toApiError(err))
  },
)

export const http = {
  get: async (url, config) => unwrap((await api.get(url, config)).data),
  post: async (url, body, config) => unwrap((await api.post(url, body, config)).data),
  put: async (url, body, config) => unwrap((await api.put(url, body, config)).data),
  patch: async (url, body, config) => unwrap((await api.patch(url, body, config)).data),
  delete: async (url, config) => unwrap((await api.delete(url, config)).data),
  /**
   * For endpoints that return a file rather than an ApiResponse envelope.
   *
   * The Accept header has to be widened here: the instance default is
   * `application/json`, which asks the server for the one thing a file
   * endpoint cannot produce. Both types are listed so that a *successful*
   * response can be the file and a *failed* one can still be our JSON error
   * envelope.
   */
  blob: async (url, config) =>
    (
      await api.get(url, {
        ...config,
        responseType: 'blob',
        headers: { Accept: 'application/pdf, application/octet-stream, application/json', ...config?.headers },
      })
    ).data,
}

/** Hands a fetched Blob to the browser as a download, then releases the object URL. */
export function saveBlob(blob, filename) {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  link.remove()
  // Revoking in the same tick can pull the URL out from under a download the
  // browser has not started reading yet. One turn of the event loop is enough.
  setTimeout(() => URL.revokeObjectURL(url), 0)
}

/**
 * Builds the multipart body the backend expects: a JSON part named `data`
 * plus one or more file parts. The JSON part must carry an explicit
 * application/json content type or Spring rejects it with 415.
 */
export function multipart(data, files = {}) {
  const form = new FormData()
  form.append('data', new Blob([JSON.stringify(data)], { type: 'application/json' }))
  for (const [name, file] of Object.entries(files)) {
    if (file) form.append(name, file)
  }
  return form
}

export default api
