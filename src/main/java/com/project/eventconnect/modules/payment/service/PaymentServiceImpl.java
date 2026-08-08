package com.project.eventconnect.modules.payment.service;

import com.project.eventconnect.modules.attendee_profile.entity.AttendeeProfile;
import com.project.eventconnect.modules.booking.entity.Booking;
import com.project.eventconnect.modules.booking.enums.BookingStatus;
import com.project.eventconnect.modules.booking.repository.BookingRepository;
import com.project.eventconnect.modules.notification.service.WebSocketNotificationService;
import com.project.eventconnect.modules.payment.client.EsewaIntentClient;
import com.project.eventconnect.modules.payment.dto.request.*;
import com.project.eventconnect.modules.payment.dto.response.*;
import com.project.eventconnect.modules.payment.entity.Payment;
import com.project.eventconnect.modules.payment.enums.PaymentMethod;
import com.project.eventconnect.modules.payment.enums.PaymentProvider;
import com.project.eventconnect.modules.payment.enums.PaymentStatus;
import com.project.eventconnect.modules.payment.exception.DuplicatePaymentException;
import com.project.eventconnect.modules.payment.exception.EsewaIntegrationException;
import com.project.eventconnect.modules.payment.exception.PaymentNotFoundException;
import com.project.eventconnect.modules.payment.exception.PaymentValidationException;
import com.project.eventconnect.modules.payment.mapper.PaymentMapper;
import com.project.eventconnect.modules.payment.payment_config.EsewaProperties;
import com.project.eventconnect.modules.payment.repository.PaymentRepository;
import com.project.eventconnect.modules.payment.util.EsewaSignatureUtil;
import com.project.eventconnect.modules.ticket.dto.request.TicketRequestDto;
import com.project.eventconnect.modules.ticket.dto.response.TicketResponseDto;
import com.project.eventconnect.modules.ticket.service.TicketService;
import com.project.eventconnect.shared.email.EmailService;
import com.project.eventconnect.shared.email.EmailTemplateService;
import com.project.eventconnect.shared.pdf.TicketPdfService;
import com.project.eventconnect.shared.qrcode.QrCodeService;
import com.project.eventconnect.shared.qrcode.TicketQrPayload;
import com.project.eventconnect.shared.resource.PageModel;
import com.project.eventconnect.modules.payment.client.KhaltiClient;
import com.project.eventconnect.modules.payment.dto.request.KhaltiInitiateRequest;
import com.project.eventconnect.modules.payment.dto.response.KhaltiInitiateResponse;
import com.project.eventconnect.modules.payment.dto.response.KhaltiLookupResponse;
import com.project.eventconnect.modules.payment.payment_config.KhaltiProperties;
import com.project.eventconnect.shared.security.CurrentUserProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private static final String SIGNED_FIELD_NAMES_BOOK   = "product_code,amount,transaction_uuid";
    private static final String SIGNED_FIELD_NAMES_STATUS = "booking_id,product_code,correlation_id";
    private static final String SIGNED_FIELD_NAMES_CANCEL = "booking_id,product_code";

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final PaymentMapper paymentMapper;
    private final TicketService ticketService;
    private final EmailService emailService;
    private final QrCodeService qrCodeService;
    private final TicketPdfService ticketPdfService;
    private final WebSocketNotificationService webSocketNotificationService;
    private final EmailTemplateService emailTemplateService;
    private final EsewaIntentClient esewaIntentClient;
    private final EsewaSignatureUtil esewaSignatureUtil;
    private final EsewaProperties esewaProperties;
    private final KhaltiClient khaltiClient;
    private final KhaltiProperties khaltiProperties;
    private final CurrentUserProvider currentUserProvider;
    /** Spring's configured Jackson 3 mapper, not a hand-built Jackson 2 one. */
    private final JsonMapper jsonMapper;

    // =========================================================================
    // Step 1 — Initiate eSewa Payment
    // =========================================================================

    @Override
    @Transactional
    public PaymentResponse initiateEsewaPayment(PaymentCreateRequest request) {

        Booking booking = bookingRepository.findById(request.getBookingId())
                .orElseThrow(() -> {
                    log.error("Booking not found. bookingId={}", request.getBookingId());
                    return new PaymentValidationException(
                            "Booking not found with id: " + request.getBookingId());
                });

        // Ownership is checked before the duplicate check, not after: answering
        // 409 for a booking you do not own would confirm that someone else's
        // booking exists and is already paid for. Booking ids are sequential,
        // so that is enumerable.
        assertOwnsBooking(booking);

        if (paymentRepository.existsByBooking_Id(request.getBookingId())) {
            log.error("Payment already exists for bookingId={}", request.getBookingId());
            throw new DuplicatePaymentException(
                    "Payment already exists for bookingId: " + request.getBookingId());
        }

        BigDecimal amount = booking.getTotalAmount();
        // Normalize amount to strip trailing zeroes (e.g., "100.00" -> "100") so signature and JSON match
        String amountStr = amount.stripTrailingZeros().toPlainString();
        BigDecimal normalizedAmount = new BigDecimal(amountStr);
        String transactionUuid = generateTransactionUuid();

        // Build the HMAC signature message: product_code=INTENT,amount=100,transaction_uuid=...
        LinkedHashMap<String, Object> signedFields = new LinkedHashMap<>();
        signedFields.put("product_code", esewaProperties.getProductCode());
        signedFields.put("amount", amountStr);
        signedFields.put("transaction_uuid", transactionUuid);
        String signature = esewaSignatureUtil.generateSignature(signedFields, esewaProperties.getAccessKey());

        // Build properties block (displayed inside eSewa app to the user)
        Map<String, Object> properties = Map.of(
                "customer_id", String.valueOf(booking.getAttendee().getId()),
                "remarks", "EventConnect booking for: " + booking.getEvent().getTitle()
        );

        EsewaInitializeRequest esewaRequest = EsewaInitializeRequest.builder()
                .productCode(esewaProperties.getProductCode())
                .amount(normalizedAmount)
                .transactionUuid(transactionUuid)
                .signedFieldNames(SIGNED_FIELD_NAMES_BOOK)
                .signature(signature)
                .callbackUrl(esewaProperties.getCallbackUrl())
                .redirectUrl(esewaProperties.getRedirectUrl())
                .properties(properties)
                .build();

        EsewaInitializeResponse esewaResponse = esewaIntentClient.book(esewaRequest);
        EsewaInitializeResponse.Data data = esewaResponse.getData();

        // Persist the payment in BOOKED state
        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setTransactionUuid(transactionUuid);
        payment.setEsewaBookingId(data.getBookingId());
        payment.setCorrelationId(data.getCorrelationId());
        payment.setAmount(amount);
        payment.setProvider(PaymentProvider.ESEWA);
        payment.setMethod(PaymentMethod.WALLET);
        payment.setPaymentStatus(PaymentStatus.BOOKED);
        payment.setIdempotencyKey(generateIdempotencyKey());

        booking.setPayment(payment);
        bookingRepository.save(booking);
        Payment saved = paymentRepository.save(payment);

        log.info("eSewa payment initiated. paymentId={}, esewaBookingId={}, transactionUuid={}",
                saved.getId(), data.getBookingId(), transactionUuid);

        PaymentResponse response = paymentMapper.toResponse(saved);
        response.setDeeplink(data.getDeeplink());
        return response;
    }

    // =========================================================================
    // Step 3 — Handle Callback from eSewa
    // =========================================================================

    @Override
    @Transactional
    public void handleEsewaCallback(EsewaCallbackRequest callback) {
        log.info("Received eSewa callback. correlationId={}, status={}",
                callback.getCorrelationId(), callback.getStatus());

        // Verify HMAC signature to ensure the callback is from eSewa
        LinkedHashMap<String, Object> signedFields = buildCallbackSignedFields(callback);
        boolean valid = esewaSignatureUtil.verifySignature(
                signedFields, callback.getSignature(), esewaProperties.getAccessKey());

        if (!valid) {
            log.error("eSewa callback signature verification FAILED. correlationId={}",
                    callback.getCorrelationId());
            throw new EsewaIntegrationException(
                    "eSewa callback signature verification failed. correlationId: "
                    + callback.getCorrelationId());
        }

        Payment payment = paymentRepository.findByCorrelationId(callback.getCorrelationId())
                .orElseThrow(() -> {
                    log.error("No payment found for correlationId={}", callback.getCorrelationId());
                    return new PaymentNotFoundException(
                            "Payment not found for correlationId: " + callback.getCorrelationId());
                });

        // Defence in depth. The HMAC already covers `amount`, so a mismatch
        // should be impossible while the access key is secret — which is
        // exactly why it is worth checking: it is the tripwire that fires if
        // the key ever leaks.
        assertCallbackAmountMatches(callback, payment);

        // Avoid double-processing
        if (payment.getPaymentStatus() == PaymentStatus.SUCCESS) {
            log.warn("Callback received for already-SUCCESS payment. correlationId={}",
                    callback.getCorrelationId());
            return;
        }

        PaymentStatus newStatus = parseEsewaStatus(callback.getStatus());
        payment.setPaymentStatus(newStatus);
        payment.setReferenceCode(callback.getReferenceCode());
        payment.setCallbackReceived(true);
        payment.setCallbackPayload(serializeToJson(callback));

        if (newStatus == PaymentStatus.SUCCESS) {
            Booking booking = payment.getBooking();
            booking.setBookingStatus(BookingStatus.CONFIRMED);
            bookingRepository.save(booking);

            paymentRepository.save(payment);
            issueTicketAndNotify(booking, payment);
            log.info("Payment SUCCESS via callback. paymentId={}, referenceCode={}",
                    payment.getId(), callback.getReferenceCode());

        } else {
            Booking booking = payment.getBooking();
            booking.setBookingStatus(BookingStatus.PAYMENT_FAILED);
            bookingRepository.save(booking);
            paymentRepository.save(payment);
            log.info("Payment {} via callback. paymentId={}", newStatus, payment.getId());
        }
    }

    // =========================================================================
    // Status Check (fallback when callback not received)
    // =========================================================================

    @Override
    @Transactional
    public PaymentResponse checkPaymentStatus(String esewaBookingId) {
        Payment payment = paymentRepository.findByEsewaBookingId(esewaBookingId)
                .orElseThrow(() -> {
                    log.error("No payment found for esewaBookingId={}", esewaBookingId);
                    return new PaymentNotFoundException(
                            "Payment not found for esewaBookingId: " + esewaBookingId);
                });

        assertOwnsPayment(payment);

        LinkedHashMap<String, Object> signedFields = new LinkedHashMap<>();
        signedFields.put("booking_id", payment.getEsewaBookingId());
        signedFields.put("product_code", esewaProperties.getProductCode());
        signedFields.put("correlation_id", payment.getCorrelationId());
        String signature = esewaSignatureUtil.generateSignature(signedFields, esewaProperties.getAccessKey());

        EsewaStatusCheckRequest statusRequest = EsewaStatusCheckRequest.builder()
                .bookingId(payment.getEsewaBookingId())
                .productCode(esewaProperties.getProductCode())
                .correlationId(payment.getCorrelationId())
                .signedFieldNames(SIGNED_FIELD_NAMES_STATUS)
                .signature(signature)
                .build();

        EsewaStatusCheckResponse statusResponse = esewaIntentClient.checkStatus(statusRequest);

        if (statusResponse.getData() != null) {
            PaymentStatus newStatus = parseEsewaStatus(statusResponse.getData().getStatus());
            payment.setPaymentStatus(newStatus);
            payment.setTransactionId(statusResponse.getData().getTransactionId());
            payment.setReferenceCode(statusResponse.getData().getReferenceCode());
            payment.setGatewayResponseJson(serializeToJson(statusResponse));

            Booking booking = payment.getBooking();
            if (newStatus == PaymentStatus.SUCCESS && !payment.getCallbackReceived()) {
                booking.setBookingStatus(BookingStatus.CONFIRMED);
                bookingRepository.save(booking);
                paymentRepository.save(payment);
                issueTicketAndNotify(booking, payment);
            } else {
                if (newStatus == PaymentStatus.FAILED || newStatus == PaymentStatus.CANCELED) {
                    booking.setBookingStatus(BookingStatus.PAYMENT_FAILED);
                    bookingRepository.save(booking);
                }
                paymentRepository.save(payment);
            }
            log.info("Status check completed. esewaBookingId={}, newStatus={}", esewaBookingId, newStatus);
        }

        return paymentMapper.toResponse(payment);
    }

    // =========================================================================
    // Cancel Payment
    // =========================================================================

    @Override
    @Transactional
    public PaymentResponse cancelPayment(String esewaBookingId) {
        Payment payment = paymentRepository.findByEsewaBookingId(esewaBookingId)
                .orElseThrow(() -> {
                    log.error("No payment found for esewaBookingId={}", esewaBookingId);
                    return new PaymentNotFoundException(
                            "Payment not found for esewaBookingId: " + esewaBookingId);
                });

        // The worst of the three gaps: cancelling also flips the booking to
        // CANCELLED, so an unguarded call lets anyone void a stranger's ticket.
        assertOwnsPayment(payment);

        if (payment.getPaymentStatus() != PaymentStatus.BOOKED &&
                payment.getPaymentStatus() != PaymentStatus.PENDING) {
            throw new PaymentValidationException(
                    "Cannot cancel payment in status: " + payment.getPaymentStatus());
        }

        LinkedHashMap<String, Object> signedFields = new LinkedHashMap<>();
        signedFields.put("booking_id", payment.getEsewaBookingId());
        signedFields.put("product_code", esewaProperties.getProductCode());
        String signature = esewaSignatureUtil.generateSignature(signedFields, esewaProperties.getAccessKey());

        EsewaCancelRequest cancelRequest = EsewaCancelRequest.builder()
                .bookingId(payment.getEsewaBookingId())
                .productCode(esewaProperties.getProductCode())
                .signedFieldNames(SIGNED_FIELD_NAMES_CANCEL)
                .signature(signature)
                .build();

        EsewaCancelResponse cancelResponse = esewaIntentClient.cancel(cancelRequest);

        if (cancelResponse.getData() != null) {
            payment.setPaymentStatus(PaymentStatus.CANCELED);
            Booking booking = payment.getBooking();
            booking.setBookingStatus(BookingStatus.CANCELLED);
            bookingRepository.save(booking);
            paymentRepository.save(payment);
            log.info("Payment cancelled. esewaBookingId={}", esewaBookingId);
        } else {
            log.error("eSewa cancel returned no data. code={}, error={}",
                    cancelResponse.getCode(), cancelResponse.getErrorMessage());
            throw new EsewaIntegrationException(
                    "eSewa cancel failed: " + cancelResponse.getErrorMessage());
        }

        return paymentMapper.toResponse(payment);
    }

    // =========================================================================
    // Read-only
    // =========================================================================

    // =========================================================================
    // Khalti — initiate, then confirm by lookup
    // =========================================================================

    /** Khalti bills in paisa; the booking total is in rupees. */
    private static final BigDecimal PAISA_PER_RUPEE = new BigDecimal("100");

    @Override
    @Transactional
    public PaymentResponse initiateKhaltiPayment(PaymentCreateRequest request) {

        Booking booking = bookingRepository.findById(request.getBookingId())
                .orElseThrow(() -> {
                    log.error("Booking not found. bookingId={}", request.getBookingId());
                    return new PaymentValidationException(
                            "Booking not found with id: " + request.getBookingId());
                });

        // Same ordering as the eSewa path, for the same reason — see the note there.
        assertOwnsBooking(booking);

        if (paymentRepository.existsByBooking_Id(request.getBookingId())) {
            log.error("Payment already exists for bookingId={}", request.getBookingId());
            throw new DuplicatePaymentException(
                    "Payment already exists for bookingId: " + request.getBookingId());
        }

        BigDecimal amount = booking.getTotalAmount();
        long amountPaisa = amount.multiply(PAISA_PER_RUPEE).setScale(0, RoundingMode.HALF_UP).longValueExact();
        String transactionUuid = generateTransactionUuid();

        KhaltiInitiateRequest khaltiRequest = KhaltiInitiateRequest.builder()
                .returnUrl(khaltiProperties.getReturnUrl())
                .websiteUrl(khaltiProperties.getWebsiteUrl())
                .amount(amountPaisa)
                // Khalti echoes this back on the redirect, so it has to be the
                // value we can look ourselves up by.
                .purchaseOrderId(transactionUuid)
                .purchaseOrderName(booking.getEvent().getTitle())
                .build();

        KhaltiInitiateResponse khaltiResponse = khaltiClient.initiate(khaltiRequest);

        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setTransactionUuid(transactionUuid);
        payment.setKhaltiPidx(khaltiResponse.getPidx());
        payment.setAmount(amount);
        payment.setProvider(PaymentProvider.KHALTI);
        payment.setMethod(PaymentMethod.WALLET);
        payment.setPaymentStatus(PaymentStatus.INITIATED);
        payment.setIdempotencyKey(generateIdempotencyKey());

        booking.setPayment(payment);
        bookingRepository.save(booking);
        Payment saved = paymentRepository.save(payment);

        log.info("Khalti payment initiated. paymentId={}, pidx={}, amountPaisa={}",
                saved.getId(), khaltiResponse.getPidx(), amountPaisa);

        PaymentResponse response = paymentMapper.toResponse(saved);
        // Reuses the deeplink field the frontend already follows for eSewa.
        response.setDeeplink(khaltiResponse.getPaymentUrl());
        return response;
    }

    @Override
    @Transactional
    public PaymentResponse verifyKhaltiPayment(String pidx) {
        Payment payment = paymentRepository.findByKhaltiPidx(pidx)
                .orElseThrow(() -> {
                    log.error("No payment found for Khalti pidx={}", pidx);
                    return new PaymentNotFoundException("Payment not found for pidx: " + pidx);
                });

        assertOwnsPayment(payment);

        // Already settled — re-running would double-issue the ticket.
        if (payment.getPaymentStatus() == PaymentStatus.SUCCESS) {
            log.info("Khalti payment already SUCCESS. pidx={}", pidx);
            return paymentMapper.toResponse(payment);
        }

        KhaltiLookupResponse lookup = khaltiClient.lookup(pidx);
        payment.setGatewayResponseJson(serializeToJson(lookup));
        payment.setTransactionId(lookup.getTransactionId());

        // Khalti's docs are explicit: only "Completed" may be treated as paid.
        if (mapKhaltiStatus(lookup.getStatus()) != PaymentStatus.SUCCESS) {
            payment.setPaymentStatus(mapKhaltiStatus(lookup.getStatus()));
            paymentRepository.save(payment);
            log.info("Khalti payment not completed. pidx={}, status={}", pidx, lookup.getStatus());
            return paymentMapper.toResponse(payment);
        }

        assertKhaltiAmountMatches(lookup, payment);

        Booking booking = payment.getBooking();
        payment.setPaymentStatus(PaymentStatus.SUCCESS);
        payment.setReferenceCode(lookup.getTransactionId());
        booking.setBookingStatus(BookingStatus.CONFIRMED);
        bookingRepository.save(booking);
        paymentRepository.save(payment);

        issueTicketAndNotify(booking, payment);
        log.info("Khalti payment SUCCESS. paymentId={}, pidx={}, transactionId={}",
                payment.getId(), pidx, lookup.getTransactionId());

        return paymentMapper.toResponse(payment);
    }

    private PaymentStatus mapKhaltiStatus(String status) {
        if (status == null) {
            return PaymentStatus.PENDING;
        }
        return switch (status) {
            case "Completed" -> PaymentStatus.SUCCESS;
            case "Pending" -> PaymentStatus.PENDING;
            case "Initiated" -> PaymentStatus.INITIATED;
            case "User canceled" -> PaymentStatus.CANCELED;
            case "Expired" -> PaymentStatus.FAILED;
            case "Refunded", "Partially Refunded" -> PaymentStatus.REVERTED;
            default -> {
                log.warn("Unrecognised Khalti status '{}' — treating as PENDING", status);
                yield PaymentStatus.PENDING;
            }
        };
    }

    /**
     * Refuses to confirm a booking that was underpaid.
     *
     * <p>Stricter than the eSewa equivalent because there is nothing lenient to
     * be: the amount comes back as an integer from our own lookup call, not as
     * a formatted string from an attacker-reachable callback.
     */
    private void assertKhaltiAmountMatches(KhaltiLookupResponse lookup, Payment payment) {
        Long paid = lookup.getTotalAmount();
        long expected = payment.getAmount()
                .multiply(PAISA_PER_RUPEE)
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();
        if (paid == null || paid != expected) {
            log.error("Khalti amount mismatch. pidx={}, expectedPaisa={}, paidPaisa={}",
                    lookup.getPidx(), expected, paid);
            throw new PaymentValidationException(
                    "Paid amount does not match the booking total");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentById(Long id) {
        Payment payment = paymentRepository.findById(id).orElseThrow(() -> {
            log.error("Payment not found. id={}", id);
            return new PaymentNotFoundException(id);
        });
        assertOwnsPayment(payment);
        log.info("Payment fetched. id={}, status={}", payment.getId(), payment.getPaymentStatus());
        return paymentMapper.toResponse(payment);
    }

    @Override
    @Transactional(readOnly = true)
    public PageModel<PaymentResponse> getPayments(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<PaymentResponse> result = paymentRepository.findAll(pageable)
                .map(paymentMapper::toResponse);
        log.info("Payments fetched. totalElements={}", result.getTotalElements());
        return PageModel.from(result);
    }

    // =========================================================================
    // Private helpers
    // =========================================================================

    /**
     * Records the ticket, then arranges for it to be delivered once the money
     * is definitely banked.
     *
     * <p>Only the ticket row belongs in this transaction — it must commit
     * atomically with the payment and the booking. Everything after it (QR, PDF,
     * email, WebSocket) is a side effect on the outside world, and side effects
     * must not be able to undo a payment.
     *
     * <p>This used to send the email inline. Because
     * {@link EmailService#sendHtmlEmailWithAttachment} throws on failure and the
     * caller is {@code @Transactional}, an SMTP outage rolled the whole thing
     * back: payment not SUCCESS, booking not CONFIRMED, ticket gone — while
     * eSewa had already taken the attendee's money.
     */
    private void issueTicketAndNotify(Booking booking, Payment payment) {
        TicketRequestDto ticketRequest = TicketRequestDto.builder()
                .bookingId(booking.getId())
                .paymentId(payment.getId())
                .eventId(booking.getEvent().getId())
                .attendeeId(booking.getAttendee().getId())
                .build();

        TicketResponseDto ticket = ticketService.issueTicket(ticketRequest);

        // Read every lazy association NOW, while the session is guaranteed
        // open. The delivery below runs after commit, where touching a proxy
        // would blow up with LazyInitializationException.
        TicketDelivery delivery = new TicketDelivery(
                booking.getAttendee().getUser().getEmail(),
                booking.getAttendee().getUser().getId(),
                booking.getEvent().getTitle(),
                booking.getEvent().getBasePrice(),
                booking.getEvent().getStartDateTime(),
                booking.getEvent().getEndDateTime(),
                ticket.getTicketNumber(),
                TicketQrPayload.describes(ticket.getQrCodeData(), ticket.getTicketNumber())
                        ? ticket.getQrCodeData()
                        : TicketQrPayload.build(
                                booking.getEvent().getTitle(),
                                booking.getEvent().getStartDateTime(),
                                ticket.getTicketNumber())
        );

        deliverAfterCommit(delivery);
    }

    /**
     * Defers delivery until the transaction commits, so nothing is emailed for
     * a booking that ends up rolled back.
     */
    private void deliverAfterCommit(TicketDelivery delivery) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            deliverTicket(delivery);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                deliverTicket(delivery);
            }
        });
    }

    /**
     * Best-effort. A failure here is logged loudly and swallowed: the attendee
     * has paid, the ticket exists in the database, and it stays downloadable
     * from {@code GET /api/v1/tickets/{ticketNumber}/pdf}. Re-throwing would
     * achieve nothing except noise, since the transaction has already committed.
     */
    private void deliverTicket(TicketDelivery delivery) {
        try {
            // The payload the ticket was issued with, so the emailed PDF's code
            // is identical to the one shown in the app.
            byte[] qr = qrCodeService.generateQrCode(delivery.qrPayload());
            byte[] pdf = ticketPdfService.generateTicketPdf(
                    delivery.eventTitle(),
                    delivery.basePrice(),
                    delivery.startsAt(),
                    delivery.endsAt(),
                    qr,
                    delivery.ticketNumber()
            );

            String html = emailTemplateService.buildPaymentSuccessEmail(
                    delivery.eventTitle(), delivery.ticketNumber());
            emailService.sendHtmlEmailWithAttachment(
                    delivery.recipientEmail(),
                    "Payment Successful - EventConnect Ticket",
                    html,
                    pdf,
                    "ticket.pdf"
            );

            webSocketNotificationService.sendNotification(
                    delivery.userId(), "Payment successful for event: " + delivery.eventTitle());

            log.info("Ticket delivered. ticketNumber={}", delivery.ticketNumber());

        } catch (Exception ex) {
            log.error("Ticket delivery failed AFTER a successful payment. ticketNumber={}, "
                            + "recipient={}. The payment and ticket are safe in the database and the "
                            + "PDF remains downloadable from /api/v1/tickets/{}/pdf",
                    delivery.ticketNumber(), delivery.recipientEmail(), delivery.ticketNumber(), ex);
        }
    }

    /** Everything delivery needs, flattened so no lazy proxy escapes the transaction. */
    private record TicketDelivery(
            String recipientEmail,
            Long userId,
            String eventTitle,
            BigDecimal basePrice,
            LocalDateTime startsAt,
            LocalDateTime endsAt,
            String ticketNumber,
            String qrPayload
    ) {
    }

    /** The caller must own the booking they are paying for, unless they are an admin. */
    private void assertOwnsBooking(Booking booking) {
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
     * The caller must own the payment, unless they are an admin.
     *
     * <p>Never call this from the callback handler — eSewa is not a logged-in
     * user, and its authenticity is established by the HMAC signature instead.
     */
    private void assertOwnsPayment(Payment payment) {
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

    /**
     * Rejects a callback whose amount disagrees with what was booked.
     *
     * <p>Deliberately lenient about *parsing*: a missing or unrecognisable
     * amount is logged and waved through, because refusing a genuinely
     * successful payment over a formatting difference would cost a real
     * attendee a real ticket. Only a value that parses cleanly and genuinely
     * differs is treated as an attack.
     */
    private void assertCallbackAmountMatches(EsewaCallbackRequest callback, Payment payment) {
        String raw = callback.getAmount();
        if (raw == null || raw.isBlank()) {
            log.warn("eSewa callback carried no amount to cross-check. correlationId={}",
                    callback.getCorrelationId());
            return;
        }

        BigDecimal reported;
        try {
            reported = new BigDecimal(raw.replace(",", "").trim());
        } catch (NumberFormatException ex) {
            log.warn("eSewa callback amount [{}] is not a number; skipping cross-check. correlationId={}",
                    raw, callback.getCorrelationId());
            return;
        }

        // compareTo, not equals — equals() considers 1500 and 1500.00 different.
        if (reported.compareTo(payment.getAmount()) != 0) {
            log.error("eSewa callback amount mismatch. booked={}, reported={}, correlationId={}",
                    payment.getAmount(), reported, callback.getCorrelationId());
            throw new EsewaIntegrationException(
                    "Callback amount does not match the booked amount for correlationId: "
                            + callback.getCorrelationId());
        }
    }

    /**
     * Builds the signed-fields map from the callback payload for HMAC verification.
     * The order must match signed_field_names exactly.
     */
    private LinkedHashMap<String, Object> buildCallbackSignedFields(EsewaCallbackRequest cb) {
        // signed_field_names = "product_code,amount,reference_code,correlation_id,status"
        String[] fields = cb.getSignedFieldNames().split(",");
        LinkedHashMap<String, Object> map = new LinkedHashMap<>();
        for (String field : fields) {
            switch (field.trim()) {
                case "product_code"  -> map.put("product_code",  cb.getProductCode());
                case "amount"        -> map.put("amount",         cb.getAmount());
                case "reference_code"-> map.put("reference_code", cb.getReferenceCode());
                case "correlation_id"-> map.put("correlation_id", cb.getCorrelationId());
                case "status"        -> map.put("status",          cb.getStatus());
                default              -> log.warn("Unknown signed field in callback: {}", field);
            }
        }
        return map;
    }

    private PaymentStatus parseEsewaStatus(String esewaStatus) {
        if (esewaStatus == null) return PaymentStatus.PENDING;
        return switch (esewaStatus.toUpperCase(Locale.ROOT)) {
            case "SUCCESS"  -> PaymentStatus.SUCCESS;
            case "FAILED"   -> PaymentStatus.FAILED;
            case "CANCELED" -> PaymentStatus.CANCELED;
            case "REVERTED" -> PaymentStatus.REVERTED;
            case "BOOKED"   -> PaymentStatus.BOOKED;
            default         -> PaymentStatus.PENDING;
        };
    }

    private String generateTransactionUuid() {
        return "txn-" + UUID.randomUUID().toString().replace("-", "").substring(0, 20).toUpperCase(Locale.ROOT);
    }

    private String generateIdempotencyKey() {
        String key;
        do {
            key = "IDEM-" + UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT);
        } while (paymentRepository.findByIdempotencyKey(key).isPresent());
        return key;
    }

    private String serializeToJson(Object obj) {
        try {
            return jsonMapper.writeValueAsString(obj);
        } catch (RuntimeException e) {
            // Audit trail only — never worth failing a payment over.
            log.warn("Failed to serialize gateway payload to JSON", e);
            return "{}";
        }
    }
}
