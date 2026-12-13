package com.quicklift.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class RideIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    private static final String API = "/api/v1/";

    private JsonNode call(MockHttpServletRequestBuilder request, String token, Object body, int expected) throws Exception {
        if (token != null) request.header("Authorization", "Bearer " + token);
        if (body != null) request.contentType("application/json").content(mapper.writeValueAsBytes(body));
        var result = mvc.perform(request).andExpect(status().is(expected)).andReturn();
        return mapper.readTree(result.getResponse().getContentAsByteArray());
    }

    private JsonNode register(String role) throws Exception {
        return call(post(API + "auth/register"), null, Map.ofEntries(
            Map.entry("username", role), Map.entry("email", role + "@example.invalid"),
            Map.entry("password", UUID.randomUUID().toString()), Map.entry("role", role),
            Map.entry("firstName", "Demo"), Map.entry("lastName", "Test"),
            Map.entry("licenseNumber", "DEMO"), Map.entry("licensePlate", "TEST"),
            Map.entry("vehicleType", "SEDAN"), Map.entry("vehicleModel", "Demo"),
            Map.entry("vehicleColor", "Blue")), 201);
    }

    @Test
    void driverSelectionCompletionAndPaymentRetries() throws Exception {
        String rider = register("USER").get("accessToken").asText();
        var profile = register("DRIVER");
        String driver = profile.get("accessToken").asText();
        var ride = Map.of("pickupLocation", "A", "destination", "B", "vehicleType", "SEDAN",
            "pickupLatitude", 0, "pickupLongitude", 0, "destinationLatitude", 0, "destinationLongitude", 1);
        call(post(API + "trips/estimate"), null, Map.of("pickupLocation", "A", "destination", "B", "vehicleType", "SEDAN"), 400);
        var estimate = call(post(API + "trips/estimate"), null, ride, 200);
        assertEquals("INR", estimate.get("currency").asText());
        var trip = call(post(API + "trips"), rider, ride, 200);
        assertEquals(estimate.get("estimatedFare").asDouble(), trip.get("fare").asDouble(), 0.01);
        long id = trip.get("id").asLong();
        String actions = API + "drivers/trips/" + id;
        var payment = Map.of("tripId", id, "method", "upi", "idempotencyKey", "first");
        call(post(API + "payments"), rider, payment, 409);
        call(post(API + "drivers/set-status?status=ONLINE"), driver, null, 200);
        call(post(actions + "/accept"), driver, null, 409);
        call(post(API + "trips/" + id + "/request-driver?driverId=" + profile.get("driverId")), rider, null, 200);
        call(post(actions + "/accept"), driver, null, 200);
        call(post(API + "drivers/set-status?status=ONLINE"), driver, null, 409);
        call(post(actions + "/start"), driver, null, 200);
        call(post(actions + "/complete?finalFare=100"), driver, null, 200);
        var summary = call(get(API + "drivers/summary"), driver, null, 200);
        assertEquals(1, summary.get("historyTrips").asInt());
        assertEquals(100, summary.get("earnings").asInt());
        call(post(API + "payments"), driver, payment, 403);
        var paid = call(post(API + "payments"), rider, payment, 201);
        assertEquals("UPI", paid.get("method").asText());
        assertEquals(paid.get("id"), call(post(API + "payments"), rider, payment, 201).get("id"));
        call(post(API + "payments"), rider, Map.of("tripId", id, "method", "CARD"), 409);
        call(post(API + "payments"), rider, Map.of("tripId", id, "method", "CARD", "idempotencyKey", "first"), 409);
        call(post(API + "trips/" + id + "/rating?rating=5"), rider, null, 200);
    }
}
