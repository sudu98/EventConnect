package com.project.eventconnect.modules.chat.client;

import com.project.eventconnect.modules.chat.config.GeminiProperties;
import com.project.eventconnect.modules.chat.dto.ChatMessage;
import com.project.eventconnect.modules.chat.exception.ChatIntegrationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;

/**
 * HTTP client for the Google Gemini REST API (generateContent endpoint).
 *
 * Endpoint:
 *   POST {endpoint}/{model}:generateContent
 * with the API key in the x-goog-api-key header.
 */
import org.springframework.beans.factory.annotation.Qualifier;

@Component
@Slf4j
public class GeminiClient {

    private final GeminiProperties geminiProperties;
    private final RestClient geminiRestClient;

    public GeminiClient(
            GeminiProperties geminiProperties,
            @Qualifier("geminiRestClient") RestClient geminiRestClient) {
        this.geminiProperties = geminiProperties;
        this.geminiRestClient = geminiRestClient;
    }

    public String generateReply(String systemPrompt, List<ChatMessage> messages) {
        String apiKey = geminiProperties.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            log.error("Gemini API key is not configured");
            throw new ChatIntegrationException("AI assistant is not configured. Missing API key.");
        }

        String url = geminiProperties.getEndpoint()
                + "/" + geminiProperties.getModel()
                + ":generateContent";

        GeminiRequest request = GeminiRequest.builder()
                .systemInstruction(new Instruction(List.of(new Part(systemPrompt))))
                .contents(buildContents(messages))
                .generationConfig(new GenerationConfig(
                        geminiProperties.getTemperature(),
                        geminiProperties.getMaxOutputTokens()))
                .build();

        log.info("Calling Gemini API. model={}, turns={}", geminiProperties.getModel(), messages.size());
        try {
            GeminiResponse response = geminiRestClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    // An API key is not an OAuth token: sent as "Authorization:
                    // Bearer" Google rejects it with API_KEY_SERVICE_BLOCKED.
                    // x-goog-api-key is the documented header, and unlike the
                    // ?key= query parameter it keeps the secret out of logged URLs.
                    .header("x-goog-api-key", apiKey)
                    .body(request)
                    .retrieve()
                    .body(GeminiResponse.class);

            if (response == null
                    || response.candidates() == null
                    || response.candidates().isEmpty()
                    || response.candidates().get(0).content() == null
                    || response.candidates().get(0).content().parts().isEmpty()) {
                log.error("Gemini API returned empty response");
                throw new ChatIntegrationException("AI assistant returned an empty response");
            }

            String text = response.candidates().get(0).content().parts().get(0).text();
            if (text == null || text.isBlank()) {
                log.error("Gemini API returned blank text");
                throw new ChatIntegrationException("AI assistant returned an empty reply");
            }
            return text.trim();

        } catch (RestClientResponseException ex) {
            log.error("Gemini API HTTP error. status={}, body={}", ex.getStatusCode(), ex.getResponseBodyAsString());
            throw new ChatIntegrationException("AI assistant service error: " + ex.getResponseBodyAsString(), ex);
        }
    }

    private List<GeminiContent> buildContents(List<ChatMessage> messages) {
        return messages.stream()
                .map(msg -> new GeminiContent(normalizeRole(msg.getRole()), List.of(new Part(msg.getContent()))))
                .toList();
    }

    /** Gemini expects "model" instead of "assistant" for the assistant role. */
    private String normalizeRole(String role) {
        if (role == null) {
            return "user";
        }
        return switch (role.toLowerCase()) {
            case "assistant", "model" -> "assistant";
            default -> "user";
        };
    }

    // ── Request / Response payload records ────────────────────────────────────

    private record Part(String text) {}

    private record Instruction(List<Part> parts) {}

    private record GeminiContent(String role, List<Part> parts) {}

    private record GenerationConfig(double temperature, int maxOutputTokens) {}

    private record GeminiRequest(
            Instruction systemInstruction,
            List<GeminiContent> contents,
            GenerationConfig generationConfig) {

        static GeminiRequestBuilder builder() {
            return new GeminiRequestBuilder();
        }

        static class GeminiRequestBuilder {
            private Instruction systemInstruction;
            private List<GeminiContent> contents;
            private GenerationConfig generationConfig;

            GeminiRequestBuilder systemInstruction(Instruction systemInstruction) {
                this.systemInstruction = systemInstruction;
                return this;
            }

            GeminiRequestBuilder contents(List<GeminiContent> contents) {
                this.contents = contents;
                return this;
            }

            GeminiRequestBuilder generationConfig(GenerationConfig generationConfig) {
                this.generationConfig = generationConfig;
                return this;
            }

            GeminiRequest build() {
                return new GeminiRequest(systemInstruction, contents, generationConfig);
            }
        }
    }

    private record GeminiCandidate(GeminiContent content) {}

    private record GeminiResponse(List<GeminiCandidate> candidates) {}
}
