package com.project.eventconnect.modules.chat.service;

import com.project.eventconnect.modules.chat.dto.ChatRequest;
import com.project.eventconnect.modules.chat.dto.ChatResponse;

public interface ChatService {
    ChatResponse sendMessage(ChatRequest request);
}
