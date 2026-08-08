package com.project.eventconnect.config.websocket;

import com.project.eventconnect.config.security.JwtService;
import com.project.eventconnect.modules.user.entity.User;
import com.project.eventconnect.modules.user.enums.UserStatus;
import com.project.eventconnect.modules.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Authenticates STOMP sessions.
 *
 * The HTTP handshake carries no Authorization header (browsers cannot set one on
 * a WebSocket), so the JWT arrives on the STOMP CONNECT frame instead. SUBSCRIBE
 * is then checked against the connected user — otherwise anyone could listen to
 * /topic/notifications/{someoneElse}.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class WebSocketAuthChannelInterceptor implements ChannelInterceptor {

    static final String USER_ID_ATTRIBUTE = "ec.userId";
    private static final String USER_TOPIC_PREFIX = "/topic/notifications/";

    private final JwtService jwtService;
    private final UserRepository userRepository;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            authenticate(accessor);
        } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            authorizeSubscription(accessor);
        }

        return message;
    }

    private void authenticate(StompHeaderAccessor accessor) {
        String header = accessor.getFirstNativeHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new MessagingException("Missing bearer token on STOMP CONNECT");
        }

        String email;
        try {
            email = jwtService.extractUsername(header.substring(7));
        } catch (Exception ex) {
            log.warn("STOMP CONNECT rejected — token could not be parsed: {}", ex.getMessage());
            throw new MessagingException("Invalid token on STOMP CONNECT");
        }

        User user = userRepository.findByEmailIgnoreCaseAndStatus(email, UserStatus.ACTIVE)
                .orElseThrow(() -> {
                    log.warn("STOMP CONNECT rejected — no active user for {}", email);
                    return new MessagingException("Unknown or inactive user");
                });

        Authentication authentication = new UsernamePasswordAuthenticationToken(
                user.getEmail(),
                null,
                List.of(new SimpleGrantedAuthority(user.getRoleRequest().normalized())));
        accessor.setUser(authentication);

        Map<String, Object> attributes = accessor.getSessionAttributes();
        if (attributes != null) {
            attributes.put(USER_ID_ATTRIBUTE, user.getId());
        }

        log.info("STOMP session authenticated for userId: {}", user.getId());
    }

    private void authorizeSubscription(StompHeaderAccessor accessor) {
        String destination = accessor.getDestination();
        if (destination == null || !destination.startsWith(USER_TOPIC_PREFIX)) {
            return;
        }

        Map<String, Object> attributes = accessor.getSessionAttributes();
        Object connectedId = attributes == null ? null : attributes.get(USER_ID_ATTRIBUTE);
        String requestedId = destination.substring(USER_TOPIC_PREFIX.length());

        if (connectedId == null || !connectedId.toString().equals(requestedId)) {
            log.warn("Blocked STOMP subscription to {} by userId {}", destination, connectedId);
            throw new MessagingException("Cannot subscribe to another user's notifications");
        }
    }
}
