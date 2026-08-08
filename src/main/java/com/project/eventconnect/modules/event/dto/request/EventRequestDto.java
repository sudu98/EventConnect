package com.project.eventconnect.modules.event.dto.request;


import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter

@Setter

@NoArgsConstructor

@AllArgsConstructor

public class  EventRequestDto implements Serializable {
    @NotNull(message = "Organizer id is required")
    private Long organizerId;

    @NotNull(message = "Category id is required")
    private Long categoryId;

    @NotNull(message = "Venue id is required")
    private Long venueId;

    @NotBlank(message = "Title is required")
    @Size(max = 150, message = "Title must not exceed 150 characters")
    private String title;

    @NotBlank(message = "Description is required")
    @Size(max = 500, message = "Description must not exceed 500 characters")
    private String description;

    @Size(max = 500, message = "Banner image URL is too long")
    private String bannerImageUrl;

    @NotNull(message = "Start date and time is required")
    @FutureOrPresent(message = "Start date and time must be present or future")
    private LocalDateTime startDateTime;

    @NotNull(message = "End date and time is required")
    @Future(message = "End date and time must be in the future")
    private LocalDateTime endDateTime;

    @Min(value = 1, message = "Ticket limit must be at least 1")
    private Long ticketLimit;

    @NotNull(message = "A base price is Required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Base price must be greater than 0")
    @Digits(integer = 10, fraction = 2, message = "Invalid price format")
    private BigDecimal basePrice;

}