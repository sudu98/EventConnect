package com.project.eventconnect.modules.ticket.repository;


import com.project.eventconnect.modules.ticket.entity.Ticket;
import com.project.eventconnect.modules.ticket.enums.TicketStatus;
import io.lettuce.core.dynamic.annotation.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    Optional<Ticket> findByTicketNumber(String ticketNumber);

    Page<Ticket> findByEventId(Long eventId, Pageable pageable);

    Page<Ticket> findByAttendeeId(Long attendeeId, Pageable pageable);

    List<Ticket> findByEventIdAndStatus(Long eventId, TicketStatus status);

    List<Ticket> findByBooking_Id(Long bookingId);


    boolean existsByAttendeeIdAndEventIdAndStatusNot(
            Long attendeeId, Long eventId, TicketStatus status);

    @Query("SELECT COUNT(t) FROM Ticket t")
    long totalTicketsIssued();


    @Query("SELECT COUNT(t) FROM Ticket t WHERE t.eventId = :eventId")
    long countTicketsByEventId(@Param("eventId") Long eventId);
}