package com.project.eventconnect.modules.payment.controller;

import com.project.eventconnect.modules.payment.dto.request.EsewaCallbackRequest;
import com.project.eventconnect.modules.payment.dto.request.PaymentCreateRequest;
import com.project.eventconnect.modules.payment.dto.response.PaymentResponse;
import com.project.eventconnect.modules.payment.service.PaymentService;
import com.project.eventconnect.shared.resource.ApiResponse;
import com.project.eventconnect.shared.resource.PageModel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Slf4j
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    // =========================================================================
    // eSewa Intent Payment Endpoints
    // =========================================================================

    /**
     * Step 1 — Initiate eSewa Intent Payment.
     * Authenticated: ATTENDEE only.
     * Returns deeplink that the frontend must open to redirect user to the eSewa app.
     *
     * POST /api/v1/payments/esewa/initiate
     */
    @PostMapping("/esewa/initiate")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PaymentResponse> initiateEsewaPayment(
            @RequestBody @Valid PaymentCreateRequest request) {
        log.info("eSewa initiate payment request. bookingId={}", request.getBookingId());
        return ApiResponse.success(paymentService.initiateEsewaPayment(request));
    }

    /**
     * Step 1 of the Khalti flow. ATTENDEE only.
     * Returns the hosted checkout URL the browser must be sent to.
     *
     * POST /api/v1/payments/khalti/initiate
     */
    @PostMapping("/khalti/initiate")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PaymentResponse> initiateKhaltiPayment(
            @RequestBody @Valid PaymentCreateRequest request) {
        log.info("Khalti initiate payment request. bookingId={}", request.getBookingId());
        return ApiResponse.success(paymentService.initiateKhaltiPayment(request));
    }

    /**
     * Step 2 of the Khalti flow, called once the payer lands back on the return
     * URL. ATTENDEE only.
     *
     * <p>Khalti has no server-to-server callback, so this is what actually
     * confirms a booking — the status in the redirect query string is only a
     * hint and is re-checked against /epayment/lookup here.
     *
     * POST /api/v1/payments/khalti/verify/{pidx}
     */
    @PostMapping("/khalti/verify/{pidx}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<PaymentResponse> verifyKhaltiPayment(@PathVariable String pidx) {
        log.info("Khalti verify request. pidx={}", pidx);
        return ApiResponse.success(paymentService.verifyKhaltiPayment(pidx));
    }

    /**
     * Step 3 — Receive callback from eSewa after user completes/cancels payment.
     * PUBLIC — no authentication. Security is via HMAC signature verification inside the service.
     *
     * POST /api/v1/payments/esewa/callback
     */
    @PostMapping("/esewa/callback")
    @ResponseStatus(HttpStatus.OK)
    public void handleEsewaCallback(@RequestBody EsewaCallbackRequest callback) {
        log.info("eSewa callback received. correlationId={}, status={}",
                callback.getCorrelationId(), callback.getStatus());
        paymentService.handleEsewaCallback(callback);
    }

    /**
     * Polls eSewa transaction status (fallback if callback not received within 5 min).
     * Authenticated: ATTENDEE or ADMIN.
     *
     * GET /api/v1/payments/esewa/status/{esewaBookingId}
     */
    @GetMapping("/esewa/status/{esewaBookingId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<PaymentResponse> checkPaymentStatus(
            @PathVariable String esewaBookingId) {
        log.info("Status check request. esewaBookingId={}", esewaBookingId);
        return ApiResponse.success(paymentService.checkPaymentStatus(esewaBookingId));
    }

    /**
     * Cancel a BOOKED payment that has not yet been completed.
     * Authenticated: ATTENDEE only.
     *
     * POST /api/v1/payments/esewa/cancel/{esewaBookingId}
     */
    @PostMapping("/esewa/cancel/{esewaBookingId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<PaymentResponse> cancelPayment(
            @PathVariable String esewaBookingId) {
        log.info("Cancel payment request. esewaBookingId={}", esewaBookingId);
        return ApiResponse.success(paymentService.cancelPayment(esewaBookingId));
    }

    // =========================================================================
    // Read-only Endpoints
    // =========================================================================

    /**
     * GET /api/v1/payments/{id}
     */
    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<PaymentResponse> getPaymentById(@PathVariable Long id) {
        return ApiResponse.success(paymentService.getPaymentById(id));
    }

    /**
     * GET /api/v1/payments/all  (admin only)
     */
    @GetMapping("/all")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<PageModel<PaymentResponse>> getPayments(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return ApiResponse.success(paymentService.getPayments(page, size));
    }
}