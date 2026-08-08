package com.project.eventconnect.modules.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatMessage {

    /** Must be "user" or "assistant" */
    @NotBlank(message = "Role must not be blank")
    @Pattern(regexp = "user|assistant|model", message = "Role must be 'user', 'assistant', or 'model'")
    private String role;

    @NotBlank(message = "Message content must not be blank")
    @Size(max = 4000, message = "History message content must be at most 4000 characters")
    private String content;
}
