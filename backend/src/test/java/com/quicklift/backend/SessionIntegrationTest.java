package com.quicklift.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.quicklift.backend.config.WebSocketConfig;
import com.quicklift.backend.service.RefreshTokenService;
import com.quicklift.backend.service.UserService;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class SessionIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired RefreshTokenService tokens;
    @Autowired UserService users;
    @Autowired WebSocketConfig sockets;

    private String register(String name, String role, int expected) throws Exception {
        var body = Map.of("username", name, "email", name + "@example.invalid", "password", UUID.randomUUID().toString(),
            "role", role, "firstName", "Test", "lastName", "Person");
        return mvc.perform(post("/api/v1/auth/register").contentType("application/json").content(json.writeValueAsBytes(body)))
            .andExpect(status().is(expected)).andReturn().getResponse().getContentAsString();
    }

    @Test
    void incompleteDriverRegistrationLeavesNoUser() throws Exception {
        register("incomplete", "DRIVER", 400);
        assertTrue(users.findByUsername("incomplete").isEmpty());
    }

    @Test
    void replayRevocationSurvivesAuthenticationFailure() throws Exception {
        register("rotation", "USER", 201);
        var user = users.findByUsername("rotation").orElseThrow();
        String first = tokens.issue(user).value();
        String next = tokens.issue(tokens.rotate(first)).value();
        assertThrows(BadCredentialsException.class, () -> tokens.rotate(first));
        assertThrows(BadCredentialsException.class, () -> tokens.rotate(next));
    }

    @Test
    void socketScopesSubscriptionsAndRejectsDirectBrokerWrites() throws Exception {
        var response = json.readTree(register("listener", "USER", 201));
        var connect = StompHeaderAccessor.create(StompCommand.CONNECT);
        assertThrows(AccessDeniedException.class, () -> send(connect));
        connect.setNativeHeader("Authorization", "Bearer " + response.get("accessToken").asText());
        send(connect);
        var subscription = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        subscription.setUser(connect.getUser());
        subscription.setDestination("/topic/user/" + response.get("id").asLong() + "/notifications");
        send(subscription);
        subscription.setDestination("/topic/user/99999/notifications");
        assertThrows(AccessDeniedException.class, () -> send(subscription));
        var publish = StompHeaderAccessor.create(StompCommand.SEND);
        publish.setUser(connect.getUser());
        publish.setDestination("/topic/trip/1/status");
        assertThrows(AccessDeniedException.class, () -> send(publish));
    }

    private void send(StompHeaderAccessor header) {
        header.setLeaveMutable(true);
        sockets.preSend(MessageBuilder.createMessage(new byte[0], header.getMessageHeaders()), null);
    }
}
