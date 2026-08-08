package com.project.eventconnect.shared.exception;

import com.project.eventconnect.modules.attendee_profile.exception.AttendeeProfileNotFoundException;
import com.project.eventconnect.modules.attendee_profile.exception.AttendeeProfileValidationException;
import com.project.eventconnect.modules.auth.exception.AuthValidationException;
import com.project.eventconnect.modules.auth.exception.InvalidCredentialsException;
import com.project.eventconnect.modules.booking.exception.BookingNotFoundException;
import com.project.eventconnect.modules.booking.exception.BookingValidationException;
import com.project.eventconnect.modules.booking.exception.InvalidBookingStateException;
import com.project.eventconnect.modules.category.exception.CategoryAlreadyExistsException;
import com.project.eventconnect.modules.category.exception.CategoryNotFoundException;
import com.project.eventconnect.modules.category.exception.CategoryValidationException;
import com.project.eventconnect.modules.chat.exception.ChatIntegrationException;
import com.project.eventconnect.modules.event.exception.BadRequestException;
import com.project.eventconnect.modules.event.exception.EventNotFoundException;
import com.project.eventconnect.modules.notification.exception.InvalidNotificationStatusTransitionException;
import com.project.eventconnect.modules.notification.exception.NotificationAlreadyActiveException;
import com.project.eventconnect.modules.notification.exception.NotificationNotFoundException;
import com.project.eventconnect.modules.notification.exception.NotificationTypeMisMatchException;
import com.project.eventconnect.modules.organizer_profile.exception.OrganizerNotFoundException;
import com.project.eventconnect.modules.rating.exception.DuplicateRatingException;
import com.project.eventconnect.modules.rating.exception.RatingNotAllowedException;
import com.project.eventconnect.modules.rating.exception.RatingNotFoundException;
import com.project.eventconnect.modules.organizer_profile.exception.OrganizerValidationException;
import com.project.eventconnect.modules.payment.exception.DuplicatePaymentException;
import com.project.eventconnect.modules.payment.exception.EsewaIntegrationException;
import com.project.eventconnect.modules.payment.exception.KhaltiIntegrationException;
import com.project.eventconnect.modules.payment.exception.PaymentNotFoundException;
import com.project.eventconnect.modules.payment.exception.PaymentValidationException;
import com.project.eventconnect.modules.ticket.exception.TicketAlreadyUsedException;
import com.project.eventconnect.modules.ticket.exception.TicketNotFoundException;
import com.project.eventconnect.modules.ticket.exception.TicketNotValidException;
import com.project.eventconnect.modules.user.exception.UpdateValidationException;
import com.project.eventconnect.modules.user.exception.UserAlreadyExistsException;
import com.project.eventconnect.modules.user.exception.UserNotFoundException;
import com.project.eventconnect.modules.venue.exception.VenueAlreadyExistsException;
import com.project.eventconnect.modules.venue.exception.VenueNotFoundException;
import com.project.eventconnect.modules.venue.exception.VenueValidationException;
import com.project.eventconnect.shared.exception.StorageException;
import com.project.eventconnect.shared.resource.ApiResponse;
import com.project.eventconnect.shared.resource.ErrorResponseDto;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.ValidationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.time.Instant;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // =========================================================================
    // 1. Base Exception Handling (Handles all custom exceptions inheriting BaseException)
    // =========================================================================
    @ExceptionHandler(BaseException.class)
    public ResponseEntity<ApiResponse<Void>> handleBaseException(BaseException ex, HttpServletRequest request) {
        log.warn("BaseException caught: [{}] - {}", ex.getErrorCode(), ex.getMessage());
        return buildErrorResponse(ex.getStatus(), ex.getMessage(), request);
    }

    // =========================================================================
    // 2. Authentication & Authorization Exceptions
    // =========================================================================
    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidCredentialsException(InvalidCredentialsException ex, HttpServletRequest request) {
        log.warn("Authentication failed: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.UNAUTHORIZED, ex.getMessage(), request);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthenticationException(AuthenticationException ex, HttpServletRequest request) {
        log.warn("Authentication error: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.UNAUTHORIZED, "Authentication failed: " + ex.getMessage(), request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDeniedException(AccessDeniedException ex, HttpServletRequest request) {
        log.warn("Access denied for path: {}", request.getRequestURI());
        return buildErrorResponse(HttpStatus.FORBIDDEN, "Access Denied: You do not have permission to access this resource", request);
    }

    /**
     * Rating eligibility is a permission rule, not a payload problem — the
     * request was well formed, the caller simply had not earned the right to
     * rate that event.
     */
    @ExceptionHandler(RatingNotAllowedException.class)
    public ResponseEntity<ApiResponse<Void>> handleRatingNotAllowed(RatingNotAllowedException ex, HttpServletRequest request) {
        log.warn("Rating not permitted for path {}: {}", request.getRequestURI(), ex.getMessage());
        return buildErrorResponse(HttpStatus.FORBIDDEN, ex.getMessage(), request);
    }

    @ExceptionHandler({AuthValidationException.class})
    public ResponseEntity<ApiResponse<Void>> handleAuthValidationExceptions(RuntimeException ex, HttpServletRequest request) {
        log.warn("Auth validation error: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    // =========================================================================
    // 3. Resource Not Found Exceptions (HTTP 404)
    // =========================================================================
    @ExceptionHandler({
            UserNotFoundException.class,
            AttendeeProfileNotFoundException.class,
            OrganizerNotFoundException.class,
            CategoryNotFoundException.class,
            VenueNotFoundException.class,
            EventNotFoundException.class,
            BookingNotFoundException.class,
            TicketNotFoundException.class,
            PaymentNotFoundException.class,
            NotificationNotFoundException.class,
            RatingNotFoundException.class
    })
    public ResponseEntity<ApiResponse<Void>> handleNotFoundExceptions(RuntimeException ex, HttpServletRequest request) {
        log.warn("Resource not found: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    // =========================================================================
    // 4. Resource Conflict / Already Exists Exceptions (HTTP 409)
    // =========================================================================
    @ExceptionHandler({
            UserAlreadyExistsException.class,
            CategoryAlreadyExistsException.class,
            VenueAlreadyExistsException.class,
            DuplicatePaymentException.class,
            TicketAlreadyUsedException.class,
            InvalidNotificationStatusTransitionException.class,
            InvalidBookingStateException.class,
            DuplicateRatingException.class
    })
    public ResponseEntity<ApiResponse<Void>> handleConflictExceptions(RuntimeException ex, HttpServletRequest request) {
        log.warn("Resource conflict: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    // =========================================================================
    // 5. Validation & Business Logic Violations (HTTP 400)
    // =========================================================================
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodArgumentNotValid(MethodArgumentNotValidException ex, HttpServletRequest request) {
        String validationErrors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .collect(Collectors.joining("; "));

        log.warn("Validation failed for URI [{}]: {}", request.getRequestURI(), validationErrors);
        return buildErrorResponse(HttpStatus.BAD_REQUEST, validationErrors, request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraintViolation(ConstraintViolationException ex, HttpServletRequest request) {
        String violations = ex.getConstraintViolations()
                .stream()
                .map(cv -> cv.getPropertyPath() + ": " + cv.getMessage())
                .collect(Collectors.joining("; "));

        log.warn("Constraint violation for URI [{}]: {}", request.getRequestURI(), violations);
        return buildErrorResponse(HttpStatus.BAD_REQUEST, violations, request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleHttpMessageNotReadable(HttpMessageNotReadableException ex, HttpServletRequest request) {
        log.warn("Malformed JSON payload for URI [{}]: {}", request.getRequestURI(), ex.getMessage());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "Malformed JSON request payload", request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodArgumentTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        String message = String.format("Parameter '%s' should be of type '%s'",
                ex.getName(), ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "unknown");
        log.warn("Parameter type mismatch: {}", message);
        return buildErrorResponse(HttpStatus.BAD_REQUEST, message, request);
    }

    @ExceptionHandler({
            AttendeeProfileValidationException.class,
            OrganizerValidationException.class,
            CategoryValidationException.class,
            VenueValidationException.class,
            PaymentValidationException.class,
            BookingValidationException.class,
            UpdateValidationException.class,
            TicketNotValidException.class,
            NotificationAlreadyActiveException.class,
            NotificationTypeMisMatchException.class,
            BadRequestException.class,
            IllegalArgumentException.class,
            ValidationException.class
    })
    public ResponseEntity<ApiResponse<Void>> handleDomainValidationExceptions(Exception ex, HttpServletRequest request) {
        log.warn("Domain validation error: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    // =========================================================================
    // 6. Special Integration & Framework Exceptions
    // =========================================================================
    @ExceptionHandler(StorageException.class)
    public ResponseEntity<ApiResponse<Void>> handleStorageException(StorageException ex, HttpServletRequest request) {
        log.error("Storage integration error at URI [{}]: {}", request.getRequestURI(), ex.getMessage());
        return buildErrorResponse(HttpStatus.BAD_GATEWAY, ex.getMessage(), request);
    }

    @ExceptionHandler(EsewaIntegrationException.class)
    public ResponseEntity<ApiResponse<Void>> handleEsewaIntegrationException(EsewaIntegrationException ex, HttpServletRequest request) {
        log.error("eSewa Gateway Integration Error: {}", ex.getMessage(), ex);
        return buildErrorResponse(HttpStatus.BAD_GATEWAY, "eSewa payment gateway error: " + ex.getMessage(), request);
    }

    @ExceptionHandler(KhaltiIntegrationException.class)
    public ResponseEntity<ApiResponse<Void>> handleKhaltiIntegrationException(KhaltiIntegrationException ex, HttpServletRequest request) {
        log.error("Khalti Gateway Integration Error: {}", ex.getMessage(), ex);
        return buildErrorResponse(HttpStatus.BAD_GATEWAY, "Khalti payment gateway error: " + ex.getMessage(), request);
    }

    @ExceptionHandler(ChatIntegrationException.class)
    public ResponseEntity<ApiResponse<Void>> handleChatIntegrationException(ChatIntegrationException ex, HttpServletRequest request) {
        log.error("Chat AI Integration Error: {}", ex.getMessage(), ex);
        return buildErrorResponse(HttpStatus.BAD_GATEWAY, ex.getMessage(), request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        String message = String.format("HTTP method '%s' is not supported for this endpoint. Supported methods are: %s",
                ex.getMethod(), ex.getSupportedHttpMethods());
        log.warn("Method not supported: {}", message);
        return buildErrorResponse(HttpStatus.METHOD_NOT_ALLOWED, message, request);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleMaxUploadSizeExceeded(MaxUploadSizeExceededException ex, HttpServletRequest request) {
        log.warn("Upload size limit exceeded: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.PAYLOAD_TOO_LARGE, "File upload size limit exceeded", request);
    }

    @ExceptionHandler(PdfGenerationException.class)
    public ResponseEntity<ApiResponse<Void>> handlePdfGenerationException(PdfGenerationException ex, HttpServletRequest request) {
        log.error("PDF generation failed: {}", ex.getMessage(), ex);
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to generate PDF document", request);
    }

    /**
     * A ResponseStatusException already carries the status and the message the
     * caller is meant to see. Without this it falls through to the catch-all
     * below and a deliberate 503 ("the AI assistant is not configured") reaches
     * the user as a generic 500, hiding what actually went wrong.
     */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiResponse<Void>> handleResponseStatus(ResponseStatusException ex, HttpServletRequest request) {
        HttpStatus status = HttpStatus.valueOf(ex.getStatusCode().value());
        String message = ex.getReason() != null ? ex.getReason() : status.getReasonPhrase();
        log.warn("Request failed at URI [{}]: {} {}", request.getRequestURI(), status.value(), message);
        return buildErrorResponse(status, message, request);
    }

    // =========================================================================
    // 7. Fallback Generic Exception (Catches unexpected server errors & logs trace)
    // =========================================================================
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unhandled Exception at URI [{}]", request.getRequestURI(), ex);
        return buildErrorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected internal server error occurred",
                request
        );
    }

    // =========================================================================
    // Helper Method to Build Standardized ApiResponse Error Payload
    // =========================================================================
    private ResponseEntity<ApiResponse<Void>> buildErrorResponse(HttpStatus status, String message, HttpServletRequest request) {
        ErrorResponseDto error = ErrorResponseDto.builder()
                .statusCode(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .path(request.getRequestURI())
                .time(Instant.now())
                .build();

        return ResponseEntity
                .status(status)
                .body(ApiResponse.failure(error));
    }
}
