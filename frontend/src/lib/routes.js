import { ROLES } from './constants'

/** Where a signed-in user lands when they have no specific destination. */
export function homeFor(role) {
  if (role === ROLES.ADMIN) return '/admin'
  if (role === ROLES.ORGANIZER) return '/organizer'
  if (role === ROLES.ATTENDEE) return '/my/bookings'
  return '/'
}
