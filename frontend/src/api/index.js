import { http, multipart, toPage } from '@/lib/apiClient'

/* ------------------------------------------------------------------ auth */

export const authApi = {
  register: (body) => http.post('/auth/register', body),
  login: (body) => http.post('/auth/login', body),
  /** Revokes a refresh token server-side. apiClient handles /auth/refresh itself. */
  logout: (refreshToken) => http.post('/auth/logout', { refreshToken }),
  /** Always resolves for a well-formed email — the backend will not say whether it exists. */
  forgotPassword: (email) => http.post('/auth/forgot-password', { email }),
  resetPassword: (token, newPassword) => http.post('/auth/reset-password', { token, newPassword }),
}

/* ----------------------------------------------------------------- users */

export const userApi = {
  create: (body) => http.post('/user/create-user', body),
  list: (page = 0, size = 10) =>
    http.get('/user/admin/get-users', { params: { page, size } }).then(toPage),
  getById: (id) => http.get(`/user/user/${id}`),
  update: (id, body) => http.post(`/user/update-user/${id}`, body),
  remove: (id) => http.post(`/user/delete-user/${id}`),
  adminUpdate: (id, body) => http.post(`/user/admin/update-user/${id}`, body),
}

/* ---------------------------------------------------------------- events */

/**
 * axios serializes empty strings as real query values, and the backend would
 * then treat `?search=` as a filter. Drop anything blank before sending.
 */
function prune(params) {
  return Object.fromEntries(
    Object.entries(params).filter(([, v]) => v !== undefined && v !== null && v !== ''),
  )
}

export const eventApi = {
  list: (page = 0, size = 10) => http.get('/events', { params: { page, size } }).then(toPage),
  /**
   * Server-side catalogue query. Accepts search, categoryId, venueId, city,
   * status, minPrice, maxPrice, from, to, sort, page, size.
   */
  search: (query = {}) => http.get('/events', { params: prune(query) }).then(toPage),
  getById: (id) => http.get(`/events/${id}`),
  create: (data, { eventImage, bannerImage }) =>
    http.post('/events', multipart(data, { eventImage, bannerImage })),
  update: (id, body) => http.put(`/events/${id}`, body),
  remove: (id) => http.delete(`/events/${id}`),
}

/* ------------------------------------------------------------ categories */

export const categoryApi = {
  list: (page = 0, size = 100) =>
    http.get('/category/get-all', { params: { page, size } }).then(toPage),
  getById: (id) => http.get(`/category/categories/${id}`),
  create: (data, categoryImage) => http.post('/category', multipart(data, { categoryImage })),
  update: (id, body) => http.put(`/category/categories/${id}`, body),
  remove: (id) => http.delete(`/category/categories/${id}`),
}

/* ---------------------------------------------------------------- venues */

export const venueApi = {
  list: (page = 0, size = 100) =>
    http.get('/venue/get-all', { params: { page, size } }).then(toPage),
  getById: (id) => http.get(`/venue/venues/${id}`),
  create: (data, imageFile) => http.post('/venue', multipart(data, { imageFile })),
  update: (id, body) => http.put(`/venue/venues/${id}`, body),
  remove: (id) => http.delete(`/venue/venues/${id}`),
}

/* ------------------------------------------------------------ organizers */

export const organizerApi = {
  list: (page = 0, size = 100) =>
    http.get('/organizer/all-organizers', { params: { page, size } }).then(toPage),
  getById: (id) => http.get(`/organizer/organizers/${id}`),
  create: (userId, data, profileImage) =>
    http.post(`/organizer/${userId}`, multipart(data, { profileImage })),
  update: (id, body) => http.put(`/organizer/organizers/${id}`, body),
  setStatus: (id, organizerStatus) =>
    http.patch(`/organizer/admin/organizers/${id}/status`, { organizerStatus }),
  deactivate: (id) => http.patch(`/organizer/organizers/${id}/deactive`),

  /**
   * The backend has no lookup-by-user endpoint, so page through the list until
   * the caller's profile turns up. Fine at project scale; replace with a
   * `GET /organizer/me` route if the list ever grows large.
   */
  async findByUserId(userId) {
    for (let page = 0; page < 20; page += 1) {
      const res = await organizerApi.list(page, 100)
      const hit = res.content.find((o) => o.userId === userId)
      if (hit) return hit
      if (res.last) break
    }
    return null
  },
}

/* --------------------------------------------------------------- profile */

export const attendeeApi = {
  list: (page = 0, size = 100) =>
    http.get('/attendee-profiles', { params: { page, size } }).then(toPage),
  getById: (id) => http.get(`/attendee-profiles/${id}`),
  create: (data, profileImage) => http.post('/attendee-profiles', multipart(data, { profileImage })),
  update: (id, body) => http.put(`/attendee-profiles/${id}`, body),

  /** See the note on organizerApi.findByUserId. */
  async findByUserId(userId) {
    for (let page = 0; page < 20; page += 1) {
      const res = await attendeeApi.list(page, 100)
      const hit = res.content.find((p) => p.userId === userId)
      if (hit) return hit
      if (res.last) break
    }
    return null
  },
}

/* -------------------------------------------------------------- bookings */

export const bookingApi = {
  create: (body) => http.post('/bookings', body),
  getById: (id) => http.get(`/bookings/${id}`),
  list: (page = 0, size = 10) => http.get('/bookings', { params: { page, size } }).then(toPage),
  cancel: (id, cancelReason) => http.post(`/bookings/${id}/cancel`, { cancelReason }),
  generateTicket: (id) => http.post(`/bookings/${id}/generate-ticket`),
}

/* -------------------------------------------------- admin over bookings */

export const adminBookingApi = {
  /** Admins cannot read /bookings — that route is attendee/organizer only. */
  list: (page = 0, size = 20) =>
    http.get('/admin/bookings', { params: { page, size } }).then(toPage),
  /** Cancels the booking and voids its still-usable tickets. */
  cancel: (id, cancelReason) => http.post(`/admin/bookings/${id}/cancel`, { cancelReason }),
}

/* -------------------------------------------------------------- payments */

export const paymentApi = {
  initiateEsewa: (bookingId, method = 'WALLET') =>
    http.post('/payments/esewa/initiate', { bookingId, provider: 'ESEWA', method }),
  checkStatus: (esewaBookingId) => http.get(`/payments/esewa/status/${esewaBookingId}`),
  cancel: (esewaBookingId) => http.post(`/payments/esewa/cancel/${esewaBookingId}`),

  initiateKhalti: (bookingId, method = 'WALLET') =>
    http.post('/payments/khalti/initiate', { bookingId, provider: 'KHALTI', method }),
  /**
   * Khalti has no server-to-server callback, so this call is what confirms the
   * booking — the status Khalti puts in the redirect query string is only a
   * hint and the backend re-checks it against Khalti's lookup API.
   */
  verifyKhalti: (pidx) => http.post(`/payments/khalti/verify/${pidx}`),
  getById: (id) => http.get(`/payments/${id}`),
  list: (page = 0, size = 10) => http.get('/payments/all', { params: { page, size } }).then(toPage),
}

/* --------------------------------------------------------------- tickets */

export const ticketApi = {
  issue: (body) => http.post('/tickets', body),
  getByNumber: (ticketNumber) => http.get(`/tickets/${ticketNumber}`),
  byAttendee: (attendeeId, page = 0, size = 10) =>
    http.get(`/tickets/attendee/${attendeeId}`, { params: { page, size } }).then(toPage),
  byEvent: (eventId, page = 0, size = 10) =>
    http.get(`/tickets/event/${eventId}`, { params: { page, size } }).then(toPage),
  checkedInByEvent: (eventId) => http.get(`/tickets/event/${eventId}/checked-in`),
  checkIn: (ticketNumber) => http.post(`/tickets/${ticketNumber}/check-in`),
  /** Returns a PDF Blob — pair with saveBlob() from lib/apiClient. */
  downloadPdf: (ticketNumber) => http.blob(`/tickets/${ticketNumber}/pdf`),
  cancel: (id) => http.post(`/tickets/${id}/cancel`),
}

/* --------------------------------------------------------- notifications */

export const notificationApi = {
  byUser: (userId, page = 0, size = 10) =>
    http.get(`/notifications/user/${userId}`, { params: { page, size } }).then(toPage),
  /** Status and type are separate endpoints — the backend cannot combine them. */
  byStatus: (userId, status, page = 0, size = 10) =>
    http
      .get(`/notifications/user/${userId}/status/${status}`, { params: { page, size } })
      .then(toPage),
  byType: (userId, type, page = 0, size = 10) =>
    http.get(`/notifications/user/${userId}/type/${type}`, { params: { page, size } }).then(toPage),
  unreadCount: (userId) => http.get(`/notifications/user/${userId}/unread-count`),
  markRead: (id) => http.patch(`/notifications/${id}/read`),
  markAllRead: (userId) => http.patch(`/notifications/user/${userId}/read-all`),
}

/* --------------------------------------------------------------- ratings */

export const ratingApi = {
  /** The caller is taken from the JWT — an attendee id is never accepted here. */
  rate: (eventId, score, review) => http.post('/ratings', { eventId, score, review }),
  update: (ratingId, body) => http.put(`/ratings/${ratingId}`, body),
  remove: (ratingId) => http.delete(`/ratings/${ratingId}`),
  mine: (page = 0, size = 100) => http.get('/ratings/me', { params: { page, size } }).then(toPage),
  myRatingFor: (eventId) => http.get(`/ratings/me/events/${eventId}`),
  /** Public — the review list shown on an event page. */
  forEvent: (eventId, page = 0, size = 10) =>
    http.get(`/ratings/events/${eventId}`, { params: { page, size } }).then(toPage),
  /** Public — average, count and the 1..5 histogram. */
  summary: (eventId) => http.get(`/ratings/events/${eventId}/summary`),
}

/* ------------------------------------------------------- recommendations */

export const recommendationApi = {
  /**
   * Collaborative filtering output for the signed-in attendee. Each entry
   * carries predictedRating, confidence, strategy and a reason string.
   */
  forMe: (limit = 10) => http.get('/recommendations/me', { params: { limit } }),
  /** Public — item-based "attendees who liked this also liked". */
  similarTo: (eventId, limit = 6) =>
    http.get(`/recommendations/events/${eventId}/similar`, { params: { limit } }),
}

/* ------------------------------------------------------------------ chat */

export const chatApi = {
  send: (message, history = []) => http.post('/chat', { message, history }),
}
