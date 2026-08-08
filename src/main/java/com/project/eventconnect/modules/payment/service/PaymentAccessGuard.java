package com.project.eventconnect.modules.payment.service;

import com.project.eventconnect.modules.attendee_profile.entity.AttendeeProfile;
import com.project.eventconnect.modules.booking.entity.Booking;
import com.project.eventconnect.modules.payment.entity.Payment;
import com.project.eventconnect.shared.security.CurrentUserProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/**
 * "Is this yours?" for bookings and payments.
 *
 * <p>Shared by every gateway. A payment id or a gateway reference in a URL is
 * something the caller *asserts*, not something they prove — without these
 * checks, knowing an id is the same as owning it.
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class PaymentAccessGuard {

    private final CurrentUserProvider currentUserProvider;

    public void assertOwnsBooking(Booking booking) {
        if (currentUserProvider.isAdmin()) {
            return;
        }
        AttendeeProfile caller = currentUserProvider.requireAttendee();
        Long owner = booking.getAttendee() == null ? null : booking.getAttendee().getId();
        if (!caller.getId().equals(owner)) {
            log.warn("Attendee {} attempted to pay for booking {} owned by {}",
                    caller.getId(), booking.getId(), owner);
            throw new AccessDeniedException("You can only pay for your own bookings");
        }
    }

    /**
     * <p>Never call this from a gateway callback or webhook — the gateway is not
     * a logged-in user. Their authenticity is established by a signature
     * (eSewa) or by a server-side lookup (Khalti) instead.
     */
    public void assertOwnsPayment(Payment payment) {
        if (currentUserProvider.isAdmin()) {
            return;
        }
        AttendeeProfile caller = currentUserProvider.requireAttendee();
        Long owner = payment.getBooking() == null || payment.getBooking().getAttendee() == null
                ? null
                : payment.getBooking().getAttendee().getId();
        if (!caller.getId().equals(owner)) {
            log.warn("Attendee {} attempted to access payment {} owned by {}",
                    caller.getId(), payment.getId(), owner);
            throw new AccessDeniedException("You can only access your own payments");
        }
    }
}
