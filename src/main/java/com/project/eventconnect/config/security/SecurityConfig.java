package com.project.eventconnect.config.security;


import com.project.eventconnect.shared.enums.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final UserDetailsService userDetailsService;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;


    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)  {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // Must precede the permitAll below — the first matching
                        // rule wins, so ordering is what keeps this one private.
                        .requestMatchers("/api/v1/auth/admin/**").hasRole(Role.ADMIN.name())
                        .requestMatchers("/api/v1/auth/**").permitAll()
                        // The STOMP handshake carries no Authorization header;
                        // WebSocketAuthChannelInterceptor authenticates the
                        // CONNECT frame instead.
                        .requestMatchers("/ws/**", "/ws").permitAll()
                        .requestMatchers("/api/v1/chat").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/events", "/api/v1/events/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/category/get-all", "/api/v1/category/categories/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/venue/get-all", "/api/v1/venue/venues/**").permitAll()
                        .requestMatchers("/api/v1/admin/**").hasRole(Role.ADMIN.name())
                        .requestMatchers(HttpMethod.GET, "/api/v1/user/**").hasAnyRole(Role.ADMIN.name(), Role.ORGANIZER.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/user/**").hasAnyRole(Role.ADMIN.name(), Role.ORGANIZER.name(), Role.ATTENDEE.name())
                        .requestMatchers(HttpMethod.POST, "/api/user/admin/update-user/**").hasRole(Role.ADMIN.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/category/**", "/api/v1/category").hasAnyRole(Role.ADMIN.name(), Role.ORGANIZER.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/venue/**", "/api/v1/venue").hasAnyRole(Role.ADMIN.name(), Role.ORGANIZER.name())
                        .requestMatchers(HttpMethod.GET, "/api/v1/venue/**", "/api/v1/venue/get-all").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/organizers/**").hasAnyRole(Role.ADMIN.name(), Role.ORGANIZER.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/events/**").hasAnyRole(Role.ADMIN.name(), Role.ORGANIZER.name())
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/events/**").hasAnyRole(Role.ADMIN.name(), Role.ORGANIZER.name())
                        .requestMatchers(HttpMethod.GET, "/api/v1/attendee-profiles/**").hasAnyRole(Role.ADMIN.name(), Role.ATTENDEE.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/attendee-profiles/**").hasRole(Role.ATTENDEE.name())
                        .requestMatchers(HttpMethod.GET, "/api/v1/tickets/**").hasAnyRole(Role.ATTENDEE.name(), Role.ORGANIZER.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/tickets/**").hasAnyRole(Role.ATTENDEE.name())
                        .requestMatchers(HttpMethod.GET, "/api/v1/bookings/**").hasAnyRole(Role.ATTENDEE.name(), Role.ORGANIZER.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/bookings/**").hasAnyRole(Role.ATTENDEE.name())
                        // AI Chatbot — requires authenticated user (prevents anonymous quota drain)
                        .requestMatchers(HttpMethod.POST, "/api/v1/chat").authenticated()
                        // eSewa Intent Payment endpoints
                        .requestMatchers(HttpMethod.POST, "/api/v1/payments/esewa/callback").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/payments/esewa/initiate").hasRole(Role.ATTENDEE.name())
                        // Khalti has no callback to leave public — the payer comes
                        // back through the browser and verify is called by our own
                        // frontend, so both endpoints stay attendee-only.
                        .requestMatchers(HttpMethod.POST, "/api/v1/payments/khalti/initiate").hasRole(Role.ATTENDEE.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/payments/khalti/verify/**").hasRole(Role.ATTENDEE.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/payments/esewa/cancel/**").hasRole(Role.ATTENDEE.name())
                        .requestMatchers(HttpMethod.GET, "/api/v1/payments/esewa/status/**").hasAnyRole(Role.ADMIN.name(), Role.ATTENDEE.name())
                        .requestMatchers(HttpMethod.GET, "/api/v1/payments/all").hasRole(Role.ADMIN.name())
                        .requestMatchers(HttpMethod.GET, "/api/v1/payments/**").hasAnyRole(Role.ADMIN.name(), Role.ATTENDEE.name())
                        .requestMatchers(HttpMethod.GET, "/api/v1/notifications/**").hasAnyRole(Role.ATTENDEE.name())
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/notifications/**").hasRole("ADMIN")

                        // Ratings — reviews and score summaries are public; only
                        // attendees write, and the service checks they actually
                        // held a confirmed booking before accepting one.
                        .requestMatchers(HttpMethod.GET, "/api/v1/ratings/events/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/ratings/**").hasAnyRole(Role.ATTENDEE.name(), Role.ADMIN.name())
                        .requestMatchers(HttpMethod.POST, "/api/v1/ratings/**").hasRole(Role.ATTENDEE.name())
                        .requestMatchers(HttpMethod.PUT, "/api/v1/ratings/**").hasAnyRole(Role.ATTENDEE.name(), Role.ADMIN.name())
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/ratings/**").hasAnyRole(Role.ATTENDEE.name(), Role.ADMIN.name())

                        // Recommendations — "similar events" is a public browse
                        // aid; anything personalised requires an identity.
                        .requestMatchers(HttpMethod.GET, "/api/v1/recommendations/events/*/similar").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/recommendations/attendees/**").hasAnyRole(Role.ADMIN.name(), Role.ATTENDEE.name())
                        .requestMatchers(HttpMethod.GET, "/api/v1/recommendations/**").hasRole(Role.ATTENDEE.name())

                        .anyRequest().authenticated()   // Secure default — unknown routes require auth
                )
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config)
    {
        return config.getAuthenticationManager();
    }
}