/**
 * Mock payloads shaped exactly like the backend DTOs. Verified against the
 * live API on 2026-08-06 (see e2e/live-smoke.spec.js, which asserts the real
 * server still returns these shapes).
 */

const YEAR = new Date().getFullYear() + 1

export const ok = (data) => ({ success: true, data })
export const fail = (status, message) => ({
  success: false,
  error: { statusCode: status, error: 'Error', message },
})

export const page = (content, extra = {}) => ({
  content,
  page: 0,
  size: content.length,
  totalElements: content.length,
  totalPages: 1,
  last: true,
  ...extra,
})

/* ------------------------------------------------------------- sessions */

export const SESSIONS = {
  attendee: {
    userId: 10,
    email: 'attendee@test.com',
    role: 'ATTENDEE',
    accessToken: 'mock.attendee.jwt',
    expiresIn: 3_600_000,
  },
  organizer: {
    userId: 20,
    email: 'organizer@test.com',
    role: 'ORGANIZER',
    accessToken: 'mock.organizer.jwt',
    expiresIn: 3_600_000,
  },
  admin: {
    userId: 30,
    email: 'admin@test.com',
    role: 'ADMIN',
    accessToken: 'mock.admin.jwt',
    expiresIn: 3_600_000,
  },
}

/* ------------------------------------------------------------- profiles */

export const ATTENDEE_PROFILE = {
  attendeeProfileId: 100,
  userId: 10,
  firstName: 'Asha',
  lastName: 'Gurung',
  email: 'attendee@test.com',
  gender: 'FEMALE',
  currentAddress: 'Balkumari, Lalitpur',
  profileImageUrl: null,
  emergencyContactName: 'Bikash Gurung',
  emergencyContactPhone: '9812345678',
  createdAt: '2026-01-10T09:00:00',
  modifiedAt: '2026-01-10T09:00:00',
}

export const ORGANIZER_PROFILE = {
  id: 200,
  userId: 20,
  firstName: 'Diwakar',
  lastName: 'Kandel',
  email: 'organizer@test.com',
  role: 'ORGANIZER',
  businessName: 'Apex Event Management',
  businessEmail: 'hello@apexevents.com.np',
  phoneNum: '9812345678',
  organizerType: 'BUSINESS',
  organizerStatus: 'ACTIVE',
  panNumber: 123456789,
  address: 'Durbar Marg',
  city: 'Kathmandu',
  country: 'Nepal',
  websiteUrl: 'https://apexevents.com.np',
  profileImageUrl: null,
  createdAt: '2026-01-05T09:00:00',
  modifiedAt: '2026-01-05T09:00:00',
}

export const PENDING_ORGANIZER = {
  ...ORGANIZER_PROFILE,
  id: 201,
  userId: 21,
  businessName: 'Startup Events Nepal',
  businessEmail: 'hi@startupevents.np',
  organizerStatus: 'INACTIVE',
  city: 'Pokhara',
}

/* --------------------------------------------------------------- events */

export const EVENTS = [
  {
    id: 1,
    title: 'Nepal Tech Summit 2026',
    description: "Join Nepal's premier technology conference featuring AI innovations.",
    bannerImageUrl: null,
    organizerId: 200,
    organizerBusinessName: 'Apex Event Management',
    categoryName: 'Technology & Innovation',
    categorySlug: 'technology-innovation',
    venueName: 'Kathmandu Durbar Square Plaza',
    venueAddress: 'Basantapur, Kathmandu',
    startDateTime: `${YEAR}-09-13T10:00:00`,
    endDateTime: `${YEAR}-09-14T18:00:00`,
    status: 'UPCOMING',
    ticketLimit: 500,
    basePrice: 1500.0,
    createdAt: '2026-08-03T21:04:55',
    modifiedAt: '2026-08-03T21:09:26',
  },
  {
    id: 2,
    title: 'Himalayan Acoustic Music Night',
    description: 'An evening of soulful acoustic performances under the stars.',
    bannerImageUrl: null,
    organizerId: 200,
    organizerBusinessName: 'Apex Event Management',
    categoryName: 'Music & Concerts',
    categorySlug: 'music-concerts',
    venueName: 'Pokhara Lakeside Amphitheatre',
    venueAddress: 'Lakeside, Pokhara',
    startDateTime: `${YEAR}-10-23T18:30:00`,
    endDateTime: `${YEAR}-10-23T22:00:00`,
    status: 'UPCOMING',
    ticketLimit: 300,
    basePrice: 800.0,
    createdAt: '2026-08-03T21:04:55',
    modifiedAt: '2026-08-03T21:04:55',
  },
  {
    id: 3,
    title: 'Everest Marathon Expo',
    description: 'Gear, nutrition and training talks for the Everest Marathon.',
    bannerImageUrl: null,
    organizerId: 999,
    organizerBusinessName: 'Summit Sports',
    categoryName: 'Sports & Fitness',
    categorySlug: 'sports-fitness',
    venueName: 'Bhrikutimandap Exhibition Hall',
    venueAddress: 'Bhrikutimandap, Kathmandu',
    startDateTime: `${YEAR}-11-02T09:00:00`,
    endDateTime: `${YEAR}-11-03T17:00:00`,
    status: 'UPCOMING',
    ticketLimit: 1000,
    basePrice: 500.0,
    createdAt: '2026-08-03T21:04:55',
    modifiedAt: '2026-08-03T21:04:55',
  },
  {
    id: 4,
    title: 'Retro Film Festival',
    description: 'A weekend of restored classics from South Asian cinema.',
    bannerImageUrl: null,
    organizerId: 999,
    organizerBusinessName: 'Cine Collective',
    categoryName: 'Arts & Culture',
    categorySlug: 'arts-culture',
    venueName: 'Kathmandu Durbar Square Plaza',
    venueAddress: 'Basantapur, Kathmandu',
    startDateTime: '2020-03-01T10:00:00',
    endDateTime: '2020-03-02T18:00:00',
    status: 'COMPLETED',
    ticketLimit: 200,
    basePrice: 300.0,
    createdAt: '2020-01-01T10:00:00',
    modifiedAt: '2020-01-01T10:00:00',
  },
]

export const CATEGORIES = [
  {
    id: 1,
    name: 'Music & Concerts',
    slug: 'music-concerts',
    categoryImg: null,
    displayOrder: 1,
    status: 'ACTIVE',
    isFeatured: true,
    createdAt: '2026-08-03T21:04:53',
    modifiedAt: '2026-08-03T21:04:53',
  },
  {
    id: 2,
    name: 'Technology & Innovation',
    slug: 'technology-innovation',
    categoryImg: null,
    displayOrder: 2,
    status: 'ACTIVE',
    isFeatured: true,
    createdAt: '2026-08-03T21:04:53',
    modifiedAt: '2026-08-03T21:04:53',
  },
  {
    id: 3,
    name: 'Sports & Fitness',
    slug: 'sports-fitness',
    categoryImg: null,
    displayOrder: 3,
    status: 'ACTIVE',
    isFeatured: true,
    createdAt: '2026-08-03T21:04:53',
    modifiedAt: '2026-08-03T21:04:53',
  },
  {
    id: 4,
    name: 'Arts & Culture',
    slug: 'arts-culture',
    categoryImg: null,
    displayOrder: 4,
    status: 'ACTIVE',
    isFeatured: false,
    createdAt: '2026-08-03T21:04:53',
    modifiedAt: '2026-08-03T21:04:53',
  },
]

export const VENUES = [
  {
    id: 1,
    name: 'Kathmandu Durbar Square Plaza',
    venueImg: null,
    address: 'Basantapur, Kathmandu',
    city: 'Kathmandu',
    state: 'Bagmati',
    country: 'Nepal',
    postalCode: '44600',
    capacity: 2500,
    createdAt: '2026-08-03T21:04:54',
    modifiedAt: '2026-08-03T21:04:54',
  },
  {
    id: 2,
    name: 'Pokhara Lakeside Amphitheatre',
    venueImg: null,
    address: 'Lakeside, Pokhara',
    city: 'Pokhara',
    state: 'Gandaki',
    country: 'Nepal',
    postalCode: '33700',
    capacity: 1200,
    createdAt: '2026-08-03T21:04:54',
    modifiedAt: '2026-08-03T21:04:54',
  },
]

/* ------------------------------------------------------------- bookings */

export const BOOKING_PENDING = {
  id: 500,
  bookingCode: 'BK-PENDING-500',
  eventId: 1,
  attendeeId: 100,
  bookingStatus: 'REQUESTED',
  totalTickets: 2,
  subtotalAmount: 3000.0,
  taxAmount: 390.0,
  totalAmount: 3390.0,
  currency: 'NPR',
  paymentStatus: null,
  bookedAt: '2026-08-05T12:00:00',
  confirmedAt: null,
  cancelledAt: null,
  cancelReason: null,
  items: [{ id: 1, unitPrice: 1500.0, quantity: 2, lineTotal: 3000.0 }],
  tickets: [],
}

export const BOOKING_CONFIRMED = {
  id: 501,
  bookingCode: 'BK-CONFIRMED-501',
  eventId: 2,
  attendeeId: 100,
  bookingStatus: 'CONFIRMED',
  totalTickets: 1,
  subtotalAmount: 800.0,
  taxAmount: 104.0,
  totalAmount: 904.0,
  currency: 'NPR',
  paymentStatus: 'SUCCESS',
  bookedAt: '2026-08-04T12:00:00',
  confirmedAt: '2026-08-04T12:05:00',
  cancelledAt: null,
  cancelReason: null,
  items: [{ id: 2, unitPrice: 800.0, quantity: 1, lineTotal: 800.0 }],
  tickets: [],
}

/** Belongs to a different attendee — must never appear in "my bookings". */
export const BOOKING_OTHER_ATTENDEE = {
  ...BOOKING_CONFIRMED,
  id: 502,
  bookingCode: 'BK-SOMEONE-ELSE-502',
  attendeeId: 999,
}

export const BOOKINGS = [BOOKING_PENDING, BOOKING_CONFIRMED, BOOKING_OTHER_ATTENDEE]

/* -------------------------------------------------------------- tickets */

export const TICKETS = [
  {
    id: 700,
    bookingId: 501,
    paymentId: 600,
    eventId: 2,
    attendeeId: 100,
    ticketNumber: 'TKT-2026-0001',
    qrCodeData: 'b6f0a1e2-0000-4000-8000-000000000001',
    ticketStatus: 'ISSUED',
    issuedAt: '2026-08-04T12:05:00',
    checkedInAt: null,
    createdAt: '2026-08-04T12:05:00',
    modifiedAt: '2026-08-04T12:05:00',
  },
]

/* ------------------------------------------------------------- payments */

export const PAYMENT_INITIATED = {
  id: 600,
  bookingId: 500,
  transactionUuid: 'txn-mock-0001',
  esewaBookingId: 'VkQ=',
  correlationId: '01KDJVQ3W2T1K9F1XE42P2ARPA',
  referenceCode: null,
  deeplink: 'https://rc-links.esewa.com.np/pay/VkQ=',
  transactionId: null,
  idempotencyKey: null,
  provider: 'ESEWA',
  method: 'WALLET',
  amount: 3390.0,
  paymentStatus: 'BOOKED',
  bookingStatus: 'REQUESTED',
  gatewayResponseJson: null,
  ticket: null,
}

export const PAYMENT_SUCCESS = {
  ...PAYMENT_INITIATED,
  referenceCode: '000DTSM',
  paymentStatus: 'SUCCESS',
  bookingStatus: 'CONFIRMED',
  ticket: TICKETS[0],
}

/* ---------------------------------------------------------------- users */

export const USERS = [
  {
    id: 10,
    firstName: 'Asha',
    lastName: 'Gurung',
    email: 'attendee@test.com',
    role: 'ATTENDEE',
    status: 'ACTIVE',
    createdAt: '2026-01-10T09:00:00',
    modifiedAt: '2026-01-10T09:00:00',
  },
  {
    id: 20,
    firstName: 'Diwakar',
    lastName: 'Kandel',
    email: 'organizer@test.com',
    role: 'ORGANIZER',
    status: 'ACTIVE',
    createdAt: '2026-01-05T09:00:00',
    modifiedAt: '2026-01-05T09:00:00',
  },
  {
    id: 30,
    firstName: 'Site',
    lastName: 'Admin',
    email: 'admin@test.com',
    role: 'ADMIN',
    status: 'ACTIVE',
    createdAt: '2026-01-01T09:00:00',
    modifiedAt: '2026-01-01T09:00:00',
  },
]

/* -------------------------------------------------------- notifications */

export const NOTIFICATIONS = [
  {
    id: 900,
    userId: 10,
    type: 'IN_APP',
    templateCode: 'BOOKING_CONFIRMED',
    subject: 'Booking confirmed',
    message: 'Your ticket for Himalayan Acoustic Music Night is ready.',
    status: 'PENDING',
    scheduledAt: null,
    sentAt: null,
    readAt: null,
    metaJson: null,
    createdAt: '2026-08-04T12:05:00',
    modifiedAt: '2026-08-04T12:05:00',
  },
]
