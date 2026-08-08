package com.project.eventconnect.shared.email;


import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/email")
@RequiredArgsConstructor
public class EmailTestController {

    private final EmailService emailService;
    @Value("${app.email.test-recipient}")
    private String testRecipient;
    @GetMapping("/test")
    public String testEmail() {

        emailService.sendEmail(
                testRecipient,
                "EventConnect Test Email",
                "This is a test email from Event of diwakar Birthday"
        );

        return "Email sent successfully";
    }
}