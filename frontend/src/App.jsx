import { Route, Routes } from 'react-router-dom'

import PublicLayout from '@/layouts/PublicLayout'
import DashboardLayout from '@/layouts/DashboardLayout'
import ProtectedRoute from '@/components/ProtectedRoute'
import { ROLES } from '@/lib/constants'

import Home from '@/pages/Home'
import Events from '@/pages/Events'
import EventDetail from '@/pages/EventDetail'
import NotFound from '@/pages/NotFound'

import Login from '@/pages/auth/Login'
import Register from '@/pages/auth/Register'
import ForgotPassword from '@/pages/auth/ForgotPassword'
import ResetPassword from '@/pages/auth/ResetPassword'

import ProfileSetup from '@/pages/attendee/ProfileSetup'
import Profile from '@/pages/attendee/Profile'
import MyBookings from '@/pages/attendee/MyBookings'
import MyTickets from '@/pages/attendee/MyTickets'
import RateEvents from '@/pages/attendee/RateEvents'
import ForYou from '@/pages/attendee/ForYou'
import Notifications from '@/pages/attendee/Notifications'
import Checkout from '@/pages/attendee/Checkout'
import PaymentResult from '@/pages/attendee/PaymentResult'

import OrganizerDashboard from '@/pages/organizer/OrganizerDashboard'
import OrganizerEvents from '@/pages/organizer/OrganizerEvents'
import EventForm from '@/pages/organizer/EventForm'
import OrganizerBookings from '@/pages/organizer/OrganizerBookings'
import CheckIn from '@/pages/organizer/CheckIn'
import OrganizerProfile from '@/pages/organizer/OrganizerProfile'

import AdminDashboard from '@/pages/admin/AdminDashboard'
import AdminUsers from '@/pages/admin/AdminUsers'
import AdminBookings from '@/pages/admin/AdminBookings'
import AdminOrganizers from '@/pages/admin/AdminOrganizers'
import AdminCategories from '@/pages/admin/AdminCategories'
import AdminVenues from '@/pages/admin/AdminVenues'
import AdminPayments from '@/pages/admin/AdminPayments'

export default function App() {
  return (
    <Routes>
      {/* Auth screens use their own full-bleed layout */}
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route path="/forgot-password" element={<ForgotPassword />} />
      {/* Target of the emailed reset link; the token arrives as ?token=... */}
      <Route path="/reset-password" element={<ResetPassword />} />

      {/* Public site + attendee area */}
      <Route element={<PublicLayout />}>
        <Route index element={<Home />} />
        <Route path="events" element={<Events />} />
        <Route path="events/:id" element={<EventDetail />} />

        {/* eSewa redirects here after checkout — reachable while signed in */}
        <Route element={<ProtectedRoute />}>
          <Route path="payment/result" element={<PaymentResult />} />
          <Route path="my/profile" element={<Profile />} />
        </Route>

        <Route element={<ProtectedRoute roles={[ROLES.ATTENDEE]} />}>
          <Route path="my/profile/setup" element={<ProfileSetup />} />
          <Route path="my/bookings" element={<MyBookings />} />
          <Route path="my/tickets" element={<MyTickets />} />
          <Route path="my/ratings" element={<RateEvents />} />
          <Route path="my/for-you" element={<ForYou />} />
          <Route path="my/notifications" element={<Notifications />} />
          <Route path="checkout/:bookingId" element={<Checkout />} />
        </Route>

        <Route path="*" element={<NotFound />} />
      </Route>

      {/* Organizer console */}
      <Route element={<ProtectedRoute roles={[ROLES.ORGANIZER]} />}>
        <Route path="/organizer" element={<DashboardLayout />}>
          <Route index element={<OrganizerDashboard />} />
          <Route path="events" element={<OrganizerEvents />} />
          <Route path="events/new" element={<EventForm />} />
          <Route path="events/:id/edit" element={<EventForm />} />
          <Route path="bookings" element={<OrganizerBookings />} />
          <Route path="check-in" element={<CheckIn />} />
          <Route path="profile" element={<OrganizerProfile />} />
        </Route>
      </Route>

      {/* Admin console */}
      <Route element={<ProtectedRoute roles={[ROLES.ADMIN]} />}>
        <Route path="/admin" element={<DashboardLayout />}>
          <Route index element={<AdminDashboard />} />
          <Route path="users" element={<AdminUsers />} />
          <Route path="organizers" element={<AdminOrganizers />} />
          <Route path="categories" element={<AdminCategories />} />
          <Route path="venues" element={<AdminVenues />} />
          <Route path="bookings" element={<AdminBookings />} />
          <Route path="payments" element={<AdminPayments />} />
        </Route>
      </Route>
    </Routes>
  )
}
