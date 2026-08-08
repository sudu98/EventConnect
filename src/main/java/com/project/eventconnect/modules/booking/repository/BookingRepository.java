package com.project.eventconnect.modules.booking.repository;


import com.project.eventconnect.modules.booking.entity.Booking;
import com.project.eventconnect.modules.booking.enums.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    Optional<Booking> findByBookingCode(String bookingCode);

    @Query(
            value = "SELECT DISTINCT b FROM Booking b LEFT JOIN FETCH b.items",
            countQuery = "SELECT COUNT(b) FROM Booking b"
    )
    Page<Booking> findAllWithItems(Pageable pageable);

    @Query("""
           SELECT COALESCE(SUM(b.totalTickets), 0)
           FROM Booking b
           WHERE b.event.id = :eventId
           AND b.bookingStatus IN :statuses
           """)
    Long sumBookedTicketsByEventIdAndStatuses(
            @Param("eventId") Long eventId,
            @Param("statuses") List<BookingStatus> statuses
    );
    @Query("SELECT COUNT(b) FROM Booking b")
    long totalBookings();

    @Query("SELECT COALESCE(SUM(b.totalTickets), 0) FROM Booking b WHERE b.bookingStatus = 'CONFIRMED'")
    long totalBookedTickets();


    @Query("SELECT COUNT(b) FROM Booking b WHERE b.event.id = :eventId AND b.bookingStatus = 'CONFIRMED'")
    long countBookingsByEventId(@Param("eventId") Long eventId);

    /** Proof of attendance — the gate an attendee must pass before rating an event. */
    boolean existsByEvent_IdAndAttendee_IdAndBookingStatus(
            Long eventId, Long attendeeId, BookingStatus bookingStatus);

    /**
     * Events this attendee already holds a live booking for. The recommender
     * drops them from its candidate set: suggesting an event someone has
     * already paid for is wasted screen space.
     */
    @Query("""
           SELECT DISTINCT b.event.id
           FROM Booking b
           WHERE b.attendee.id = :attendeeId
           AND b.bookingStatus IN :statuses
           """)
    List<Long> findEventIdsByAttendeeIdAndStatuses(
            @Param("attendeeId") Long attendeeId,
            @Param("statuses") List<BookingStatus> statuses
    );

}