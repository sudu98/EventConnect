// Mirrors the backend enums in com.project.eventconnect.**.enums

export const ROLES = { ADMIN: 'ADMIN', ORGANIZER: 'ORGANIZER', ATTENDEE: 'ATTENDEE' }

export const EVENT_STATUS = ['DRAFT', 'UPCOMING', 'ONGOING', 'COMPLETED', 'CANCELLED', 'CLOSED']
export const BOOKING_STATUS = [
  'REQUESTED',
  'PENDING_PAYMENT',
  'CONFIRMED',
  'CANCELLED',
  'REJECTED',
  'EXPIRED',
  'PAYMENT_FAILED',
]
export const PAYMENT_STATUS = [
  'INITIATED',
  'BOOKED',
  'PENDING',
  'SUCCESS',
  'FAILED',
  'CANCELED',
  'REVERTED',
]
export const TICKET_STATUS = ['RESERVED', 'ISSUED', 'CHECKED_IN', 'CANCELLED']
export const USER_STATUS = ['ACTIVE', 'INACTIVE', 'DELETED']
export const CATEGORY_STATUS = ['ACTIVE', 'INACTIVE']
export const ORGANIZER_STATUS = ['ACTIVE', 'INACTIVE', 'SUSPENDED']
export const ORGANIZER_TYPES = [
  'BUSINESS',
  'FINANCE',
  'EDUCATION',
  'TECH',
  'GOVERNMENT',
  'HEALTH',
  'HOSPITALITY',
]
export const GENDERS = ['MALE', 'FEMALE', 'OTHER']
export const NOTIFICATION_STATUS = ['PENDING', 'SENT', 'READ', 'FAILED']
export const NOTIFICATION_TYPES = ['EMAIL', 'SMS', 'PUSH', 'IN_APP']

/** Maps every status value to a Badge tone. Anything unlisted renders neutral. */
export const STATUS_TONE = {
  // green — terminal happy states
  ACTIVE: 'green',
  CONFIRMED: 'green',
  SUCCESS: 'green',
  ISSUED: 'green',
  CHECKED_IN: 'green',
  COMPLETED: 'green',
  SENT: 'green',
  READ: 'slate',
  // amber — waiting on something
  PENDING: 'amber',
  PENDING_PAYMENT: 'amber',
  REQUESTED: 'amber',
  INITIATED: 'amber',
  BOOKED: 'amber',
  RESERVED: 'amber',
  DRAFT: 'amber',
  ONGOING: 'amber',
  // red — failed or blocked
  FAILED: 'red',
  PAYMENT_FAILED: 'red',
  REJECTED: 'red',
  SUSPENDED: 'red',
  DELETED: 'red',
  // slate — inactive / withdrawn
  CANCELLED: 'slate',
  CANCELED: 'slate',
  EXPIRED: 'slate',
  INACTIVE: 'slate',
  REVERTED: 'slate',
  CLOSED: 'slate',
  UPCOMING: 'brand',
}

/** Backend applies this on top of the subtotal (app.booking.vat-rate). */
export const VAT_RATE = 0.13

export const PAGE_SIZE = 9

export const PASSWORD_RULE =
  'At least 8 characters with one uppercase, one lowercase, one digit and one special character (@#$%^&+=!).'
