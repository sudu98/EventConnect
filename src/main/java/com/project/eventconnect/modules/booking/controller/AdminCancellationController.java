package com.project.eventconnect.modules.booking.controller;

import com.project.eventconnect.modules.booking.dto.request.BookingCancelRequest;
import com.project.eventconnect.modules.booking.dto.response.BookingResponse;
import com.project.eventconnect.modules.booking.service.BookingService;
import com.project.eventconnect.shared.resource.ApiResponse;
import com.project.eventconnect.shared.resource.PageModel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Administrative view over bookings.
 *
 * Lives under /api/v1/admin/** so SecurityConfig's blanket admin rule applies;
 * the method-level annotations restate it so the guarantee survives a refactor
 * of that config.
 */
@RestController
@RequestMapping("/api/v1/admin/bookings")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminCancellationController {

    private final BookingService bookingService;

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<PageModel<BookingResponse>> getBookings(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
    ) {
        return ApiResponse.success(bookingService.getBookings(page, size));
    }

    /**
     * Cancels a booking on the attendee's behalf and voids its usable tickets.
     * Note this does not issue a payment refund — eSewa refunds are handled
     * out of band.
     */
    @PostMapping("/{id}/cancel")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<BookingResponse> cancelBooking(
            @PathVariable Long id,
            @Valid @RequestBody BookingCancelRequest request
    ) {
        return ApiResponse.success(bookingService.adminCancelBooking(id, request));
    }
}
