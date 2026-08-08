import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { authApi, attendeeApi, organizerApi } from '@/api'
import { AuthContext } from './authContextObject'
import { REFRESH_KEY, SESSION_KEY, TOKEN_KEY } from '@/lib/apiClient'
import { ROLES } from '@/lib/constants'

function readSession() {
  try {
    const raw = localStorage.getItem(SESSION_KEY)
    if (!raw) return null
    const session = JSON.parse(raw)
    // expiresAt is stamped at login from AuthResponse.expiresIn. An expired
    // access token is recoverable for as long as a refresh token survives — the
    // first 401 rotates it silently — so only drop the session without one.
    const expired = session.expiresAt && session.expiresAt < Date.now()
    if (expired && !localStorage.getItem(REFRESH_KEY)) return null
    return session
  } catch {
    return null
  }
}

export function AuthProvider({ children }) {
  const [session, setSession] = useState(readSession)
  // The role-specific profile row (AttendeeProfile / Organizer). Null means the
  // user signed up but never completed onboarding — several actions need it.
  const [profile, setProfile] = useState(null)
  const [profileLoading, setProfileLoading] = useState(false)
  const loadedFor = useRef(null)

  const logout = useCallback(() => {
    // Revoke server-side so the refresh token cannot outlive the sign-out.
    // Already-cleared storage (the 401 path below) leaves nothing to revoke.
    const refreshToken = localStorage.getItem(REFRESH_KEY)
    if (refreshToken) authApi.logout(refreshToken).catch(() => {})

    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(SESSION_KEY)
    localStorage.removeItem(REFRESH_KEY)
    loadedFor.current = null
    setSession(null)
    setProfile(null)
  }, [])

  // The axios interceptor fires this once a refresh has failed or was impossible.
  useEffect(() => {
    window.addEventListener('ec:unauthorized', logout)
    return () => window.removeEventListener('ec:unauthorized', logout)
  }, [logout])

  // A silent refresh keeps the same user signed in — only the deadline moves.
  useEffect(() => {
    const onRefreshed = (event) => {
      const auth = event.detail
      setSession((prev) => {
        if (!prev) return prev
        const next = { ...prev, expiresAt: Date.now() + (auth.expiresIn ?? 3600000) }
        localStorage.setItem(SESSION_KEY, JSON.stringify(next))
        return next
      })
    }
    window.addEventListener('ec:refreshed', onRefreshed)
    return () => window.removeEventListener('ec:refreshed', onRefreshed)
  }, [])

  const persist = useCallback((auth) => {
    const next = {
      userId: auth.userId,
      email: auth.email,
      role: auth.role,
      expiresAt: Date.now() + (auth.expiresIn ?? 3600000),
    }
    localStorage.setItem(TOKEN_KEY, auth.accessToken)
    localStorage.setItem(SESSION_KEY, JSON.stringify(next))
    if (auth.refreshToken) localStorage.setItem(REFRESH_KEY, auth.refreshToken)
    loadedFor.current = null
    setSession(next)
    return next
  }, [])

  const login = useCallback(
    async (credentials) => persist(await authApi.login(credentials)),
    [persist],
  )

  const register = useCallback(async (body) => authApi.register(body), [])

  const refreshProfile = useCallback(async () => {
    if (!session) return null
    const loader =
      session.role === ROLES.ATTENDEE
        ? attendeeApi.findByUserId
        : session.role === ROLES.ORGANIZER
          ? organizerApi.findByUserId
          : null
    if (!loader) return null

    setProfileLoading(true)
    try {
      const found = await loader(session.userId)
      setProfile(found)
      return found
    } catch {
      // A missing or forbidden profile is not fatal — the UI prompts for setup.
      setProfile(null)
      return null
    } finally {
      setProfileLoading(false)
    }
  }, [session])

  // Resolve the profile once per signed-in user.
  useEffect(() => {
    if (!session) return
    if (session.role === ROLES.ADMIN) return
    if (loadedFor.current === session.userId) return
    loadedFor.current = session.userId
    refreshProfile()
  }, [session, refreshProfile])

  const value = useMemo(
    () => ({
      session,
      user: session,
      role: session?.role ?? null,
      isAuthenticated: Boolean(session),
      isAdmin: session?.role === ROLES.ADMIN,
      isOrganizer: session?.role === ROLES.ORGANIZER,
      isAttendee: session?.role === ROLES.ATTENDEE,
      profile,
      profileLoading,
      /** AttendeeProfile.id — what BookingCreateRequest.attendeeId expects. */
      attendeeId: profile?.attendeeProfileId ?? null,
      /** Organizer.id — what EventRequestDto.organizerId expects. */
      organizerId: session?.role === ROLES.ORGANIZER ? (profile?.id ?? null) : null,
      login,
      register,
      logout,
      refreshProfile,
      setProfile,
    }),
    [session, profile, profileLoading, login, register, logout, refreshProfile],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
