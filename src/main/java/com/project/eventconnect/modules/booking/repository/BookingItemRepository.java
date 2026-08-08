package com.project.eventconnect.modules.booking.repository;


import com.project.eventconnect.modules.booking.entity.BookingItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookingItemRepository extends JpaRepository<BookingItem, Long> {
    List<BookingItem> findByBooking_Id(Long bookingId);
}