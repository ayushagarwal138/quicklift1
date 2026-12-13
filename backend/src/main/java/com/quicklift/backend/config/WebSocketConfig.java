package com.quicklift.backend.config;

import com.quicklift.backend.model.TripStatus;
import com.quicklift.backend.model.User;
import com.quicklift.backend.repository.DriverRepository;
import com.quicklift.backend.repository.TripRepository;
import com.quicklift.backend.service.UserService;
import com.quicklift.backend.util.JwtTokenUtil;
import java.util.Arrays;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer, ChannelInterceptor {
    private static final Pattern TRIP = Pattern.compile("/topic/trip/([0-9]+)/(status|chat|location)");
    private final JwtTokenUtil jwt;
    private final UserService users;
    private final DriverRepository drivers;
    private final TripRepository trips;

    @Value("${app.cors.allowed-origins}")
    private String allowedOrigins;

    public WebSocketConfig(JwtTokenUtil jwt, UserService users, DriverRepository drivers, TripRepository trips) {
        this.jwt = jwt;
        this.users = users;
        this.drivers = drivers;
        this.trips = trips;
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
            .setAllowedOrigins(Arrays.stream(allowedOrigins.split(",")).map(String::trim).toArray(String[]::new))
            .withSockJS();
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(this);
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        var frame = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (frame == null || frame.getCommand() == null) return message;
        var command = frame.getCommand();
        if (command == StompCommand.CONNECT || command == StompCommand.STOMP) {
            String header = frame.getFirstNativeHeader("Authorization");
            if (header == null || !header.startsWith("Bearer ") || !jwt.validateToken(header.substring(7))) {
                throw new AccessDeniedException("Authentication required");
            }
            User user = enabledUser(jwt.extractUsername(header.substring(7)));
            frame.setUser(new UsernamePasswordAuthenticationToken(user.getUsername(), null, user.getAuthorities()));
            frame.removeNativeHeader("Authorization");
        } else if (command == StompCommand.SUBSCRIBE || command == StompCommand.SEND) {
            String destination = frame.getDestination();
            if (frame.getUser() == null || destination == null) throw new AccessDeniedException("Missing identity or destination");
            User actor = enabledUser(frame.getUser().getName());
            boolean allowed = command == StompCommand.SEND
                ? destination.matches("/app/(chat|location)/[0-9]+")
                : canSubscribe(actor, destination);
            if (!allowed) throw new AccessDeniedException("Destination denied");
        }
        return message;
    }

    private User enabledUser(String username) {
        return users.findByUsername(username).filter(User::isEnabled)
            .orElseThrow(() -> new AccessDeniedException("Account unavailable"));
    }

    private boolean canSubscribe(User actor, String destination) {
        if (destination.equals("/topic/user/" + actor.getId() + "/notifications")) return true;
        if (destination.startsWith("/topic/driver/")) {
            return drivers.findByUserId(actor.getId()).map(driver -> {
                String prefix = "/topic/driver/" + driver.getId();
                return destination.equals(prefix + "/requests") || destination.equals(prefix + "/status");
            }).orElse(false);
        }
        var match = TRIP.matcher(destination);
        if (!match.matches()) return false;
        // A requested driver can still be replaced. Wait for acceptance before granting a subscription.
        return trips.findById(Long.valueOf(match.group(1))).map(trip ->
            trip.getUser().getId().equals(actor.getId()) ||
            (trip.getStatus() != TripStatus.REQUESTED && trip.getDriver() != null &&
             trip.getDriver().getUser().getId().equals(actor.getId()))
        ).orElse(false);
    }
}
