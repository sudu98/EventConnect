package com.project.eventconnect.shared.email;


import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

@Service
@RequiredArgsConstructor
public class EmailTemplateService {

    private final SpringTemplateEngine templateEngine;

    public String buildPaymentSuccessEmail(String eventName, String ticketNumber) {

        Context context = new Context();
        context.setVariable("eventName", eventName);
        context.setVariable("ticketNumber", ticketNumber);

        return templateEngine.process("payment-success", context);
    }

    public String buildPasswordResetEmail(String firstName, String resetLink, long expiryMinutes) {

        Context context = new Context();
        context.setVariable("firstName", firstName);
        context.setVariable("resetLink", resetLink);
        context.setVariable("expiryMinutes", expiryMinutes);

        return templateEngine.process("password-reset", context);
    }
}