package com.project.eventconnect.modules.ticket.mapper;

import com.project.eventconnect.modules.ticket.dto.request.TicketRequestDto;
import com.project.eventconnect.modules.ticket.dto.response.TicketResponseDto;
import com.project.eventconnect.modules.ticket.entity.Ticket;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.*;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper (componentModel = "spring")
public interface TicketMapper {
    @Mapping(target = "booking.id", source = "bookingId")
    // issueTicket resolves the payment itself and attaches the managed entity.
    // Mapping payment.id here builds a Payment even when paymentId is null,
    // which flushes as a transient reference and fails the whole insert.
    @Mapping(target = "payment", ignore = true)
    @Mapping(target = "ticketNumber", ignore = true)
    @Mapping(target = "qrCodeData", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "issuedAt", ignore = true)
    @Mapping(target = "checkedInAt", ignore = true)
    Ticket toEntity(TicketRequestDto dto);

    @Mapping(source = "status", target = "ticketStatus")
    @Mapping(target = "bookingId", source = "booking.id")
    @Mapping(target = "paymentId", source = "payment.id")
    TicketResponseDto toResponseDto(Ticket ticket);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "booking.id", source = "bookingId")
    @Mapping(target = "payment.id", source = "paymentId")
    @Mapping(target = "ticketNumber", ignore = true)
    @Mapping(target = "qrCodeData", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "issuedAt", ignore = true)
    @Mapping(target = "checkedInAt", ignore = true)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "modifiedAt", ignore = true)
    void partialUpdate(TicketRequestDto dto, @MappingTarget Ticket ticket);

}