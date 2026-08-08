package com.project.eventconnect.modules.chat.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatRequest {

    @NotBlank(message = "Message must not be blank")
    @Size(max = 2000, message = "Message must be at most 2000 characters")
    private String message;

    /** Optional recent conversation history (user/assistant turns). Max 20 turns. */
    @Size(max = 20, message = "History may not exceed 20 conversation turns")
    @Valid
    private List<ChatMessage> history;
}
