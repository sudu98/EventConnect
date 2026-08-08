package com.project.eventconnect.modules.payment.repository;

import com.project.eventconnect.modules.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    // ==========================
    // Booking
    // ==========================

    boolean existsByBooking_Id(Long bookingId);

    Optional<Payment> findByBooking_Id(Long bookingId);

    // ==========================
    // eSewa Payment
    // ==========================

    Optional<Payment> findByTransactionUuid(String transactionUuid);

    Optional<Payment> findByEsewaBookingId(String esewaBookingId);

    Optional<Payment> findByKhaltiPidx(String khaltiPidx);

    Optional<Payment> findByCorrelationId(String correlationId);

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    // ==========================
    // Analytics
    // ==========================

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.paymentStatus = 'SUCCESS'
            """)
    BigDecimal totalRevenue();

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.booking.event.id = :eventId
            AND p.paymentStatus = 'SUCCESS'
            """)
    BigDecimal getRevenueByEventId(@Param("eventId") Long eventId);

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.booking.event.organizer.id = :organizerId
            AND p.paymentStatus = 'SUCCESS'
            """)
    BigDecimal getRevenueByOrganizerId(@Param("organizerId") Long organizerId);
}