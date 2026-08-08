package com.project.eventconnect.modules.payment.service;

import com.project.eventconnect.modules.payment.dto.request.EsewaCallbackRequest;
import com.project.eventconnect.modules.payment.dto.request.PaymentCreateRequest;
import com.project.eventconnect.modules.payment.dto.response.PaymentResponse;
import com.project.eventconnect.shared.resource.PageModel;

public interface PaymentService {

    /**
     * Step 1 of eSewa Intent flow.
     * Calls eSewa /book, saves payment as BOOKED, returns deeplink to the frontend.
     */
    PaymentResponse initiateEsewaPayment(PaymentCreateRequest request);

    /**
     * Step 3 of eSewa Intent flow.
     * Called by eSewa's server via callback URL. Verifies signature, updates status,
     * issues ticket and sends email on SUCCESS.
     */
    void handleEsewaCallback(EsewaCallbackRequest callback);

    /**
     * Polls eSewa /status and updates the local payment record.
     * Used when the callback is not received within 5 minutes.
     *
     * @param esewaBookingId the booking_id returned by eSewa during initiation
     */
    PaymentResponse checkPaymentStatus(String esewaBookingId);

    /**
     * Calls eSewa /cancel for a BOOKED payment and updates local status to CANCELED.
     *
     * @param esewaBookingId the booking_id returned by eSewa during initiation
     */
    PaymentResponse cancelPayment(String esewaBookingId);

    // ─── Khalti ─────────────────────────────────────────────────────────────

    /**
     * Step 1 of the Khalti flow. Calls /epayment/initiate, stores the returned
     * pidx and hands the frontend a payment_url to redirect the browser to.
     */
    PaymentResponse initiateKhaltiPayment(PaymentCreateRequest request);

    /**
     * Step 2 of the Khalti flow, and the only one that may confirm a booking.
     *
     * <p>Khalti has no server-to-server callback — the payer just lands back on
     * the return URL with a status in the query string, which anyone can forge.
     * So the status is re-fetched from /epayment/lookup and only {@code
     * Completed} issues a ticket.
     */
    PaymentResponse verifyKhaltiPayment(String pidx);

    // ─── Read ───────────────────────────────────────────────────────────────

    PaymentResponse getPaymentById(Long id);

    PageModel<PaymentResponse> getPayments(int page, int size);
}