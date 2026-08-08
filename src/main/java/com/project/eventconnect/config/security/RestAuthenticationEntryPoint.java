package com.project.eventconnect.config.security;


import com.project.eventconnect.shared.resource.ApiResponse;
import com.project.eventconnect.shared.resource.ErrorResponseDto;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.time.Instant;

@Component
@RequiredArgsConstructor
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    /**
     * The application's own mapper, injected rather than constructed.
     *
     * <p>This used to be {@code new com.fasterxml.jackson.databind.ObjectMapper()}
     * — Jackson 2, a different library from the Jackson 3 the framework
     * serializes with, and one with no java.time support unless a module is
     * registered on it. {@link ErrorResponseDto#getTime()} is an {@link Instant},
     * so every 401 wrote its status line and then threw mid-body, leaving the
     * caller a truncated response and a reset connection.
     */
    private final JsonMapper jsonMapper;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, @NonNull AuthenticationException authException)
            throws IOException {
        ErrorResponseDto error = ErrorResponseDto.builder()
                .statusCode(HttpStatus.UNAUTHORIZED.value())
                .error(HttpStatus.UNAUTHORIZED.getReasonPhrase())
                .message("Authentication is required to access this resource")
                .time(Instant.now())
                .path(request.getRequestURI())
                .build();

        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType("application/json");
        jsonMapper.writeValue(response.getOutputStream(), ApiResponse.failure(error));
    }
}
