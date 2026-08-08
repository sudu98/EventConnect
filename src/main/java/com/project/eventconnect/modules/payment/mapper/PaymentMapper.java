package com.project.eventconnect.modules.payment.mapper;

import com.project.eventconnect.modules.payment.dto.response.PaymentResponse;
import com.project.eventconnect.modules.payment.entity.Payment;
import com.project.eventconnect.modules.ticket.mapper.TicketMapper;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = {TicketMapper.class})
public interface PaymentMapper {

    @Mapping(target = "bookingId",      source = "booking.id")
    @Mapping(target = "bookingStatus",  source = "booking.bookingStatus")
    @Mapping(target = "esewaBookingId", source = "esewaBookingId")
    @Mapping(target = "correlationId",  source = "correlationId")
    @Mapping(target = "referenceCode",  source = "referenceCode")
    @Mapping(target = "transactionUuid", source = "transactionUuid")
    @Mapping(target = "deeplink",       ignore = true)   // set manually in service after eSewa call
    @Mapping(target = "ticket",         ignore = true)   // set manually in service after ticket issuance
    PaymentResponse toResponse(Payment payment);
}
