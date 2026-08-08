package com.project.eventconnect.modules.chat.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.ai.gemini")
public class GeminiProperties {

    /** Google Gemini API key (free tier from Google AI Studio). */
    private String apiKey;

    /** Gemini model name, e.g. gemini-2.5-flash. */
    private String model = "gemini-2.5-flash";

    /** Base endpoint of the Gemini REST API (without model path). */
    private String endpoint = "https://generativelanguage.googleapis.com/v1beta/models";

    /** Max output tokens per reply. */
    private int maxOutputTokens = 1024;

    /** Sampling temperature. */
    private double temperature = 0.7;
}
