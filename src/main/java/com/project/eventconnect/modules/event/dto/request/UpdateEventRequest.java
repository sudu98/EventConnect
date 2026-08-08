package com.project.eventconnect.modules.event.dto.request;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter

@Setter

@NoArgsConstructor

@AllArgsConstructor

public class UpdateEventRequest {


    @Size(max = 150, message = "Title must not exceed 150 characters")
    private String title;


    @Size(max = 500, message = "Description must not exceed 500 characters")
    private String description;

    @Size(max = 500, message = "Banner image URL is too long")
    private String bannerImageUrl;


    @FutureOrPresent(message = "Start date and time must be present or future")
    private LocalDateTime startDateTime;


    @Future(message = "End date and time must be in the future")
    private LocalDateTime endDateTime;

    @Min(value = 1, message = "Ticket limit must be at least 1")
    private Long ticketLimit;

    @DecimalMin(value = "0.0", inclusive = false, message = "Base price must be greater than 0")
    @Digits(integer = 10, fraction = 2, message = "Invalid price format")
    private BigDecimal basePrice;

}