package com.project.eventconnect.modules.booking.controller;


import com.project.eventconnect.modules.booking.dto.request.BookingCancelRequest;
import com.project.eventconnect.modules.booking.dto.request.BookingCreateRequest;
import com.project.eventconnect.modules.booking.dto.response.BookingResponse;
import com.project.eventconnect.modules.booking.service.BookingService;
import com.project.eventconnect.modules.ticket.dto.response.TicketResponseDto;
import com.project.eventconnect.shared.resource.ApiResponse;
import com.project.eventconnect.shared.resource.PageModel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/bookings")
public class BookingController {

    private final BookingService bookingService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<BookingResponse> createBooking(@Valid @RequestBody BookingCreateRequest request) {
        BookingResponse response = bookingService.createBooking(request);
        return ApiResponse.success(response);
    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<BookingResponse> getBookingById(@PathVariable Long id) {
        BookingResponse response = bookingService.getBookingById(id);
        return ApiResponse.success(response);
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<PageModel<BookingResponse>> getBookings(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
    ) {
        PageModel<BookingResponse> response = bookingService.getBookings(page, size);
        return ApiResponse.success(response);
    }

    @PostMapping("/{id}/cancel")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<BookingResponse> cancelBooking(
            @PathVariable Long id,
            @Valid @RequestBody BookingCancelRequest request
    ) {
        BookingResponse response = bookingService.cancelBooking(id, request);
        return ApiResponse.success(response);
    }

    @PostMapping("/{id}/generate-ticket")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<TicketResponseDto> generateTicket(@PathVariable Long id) {
        TicketResponseDto response = bookingService.generateTicket(id);
        return ApiResponse.success(response);
    }
}