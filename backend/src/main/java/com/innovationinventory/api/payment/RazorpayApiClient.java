package com.innovationinventory.api.payment;

import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

@Component
public class RazorpayApiClient {

    private static final String API_BASE = "https://api.razorpay.com/v1";

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final RazorpayProperties properties;

    public RazorpayApiClient(
            HttpClient razorpayHttpClient,
            ObjectMapper objectMapper,
            RazorpayProperties properties) {
        this.httpClient = razorpayHttpClient;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    public RazorpayOrder createOrder(long amountInSubunits, String currency, String checkoutFingerprint) {
        Map<String, Object> payload = Map.of(
                "amount", amountInSubunits,
                "currency", currency,
                "receipt", "inv-" + UUID.randomUUID(),
                "notes", Map.of("checkout_fingerprint", checkoutFingerprint));
        JsonNode response = send("POST", API_BASE + "/orders", payload);
        String orderId = response.path("id").asText();
        if (orderId.isBlank()) {
            throw new RazorpayGatewayException("Razorpay returned an invalid order response");
        }
        return new RazorpayOrder(orderId, response.path("amount").asLong(), response.path("currency").asText());
    }

    public RazorpayOrder fetchOrder(String orderId) {
        String encodedOrderId = URLEncoder.encode(orderId, StandardCharsets.UTF_8);
        JsonNode response = send("GET", API_BASE + "/orders/" + encodedOrderId, null);
        String returnedOrderId = response.path("id").asText();
        String fingerprint = response.path("notes").path("checkout_fingerprint").asText();
        if (!orderId.equals(returnedOrderId) || fingerprint.isBlank()) {
            throw new RazorpayGatewayException("Razorpay order details could not be verified");
        }
        return new RazorpayOrder(
                returnedOrderId,
                response.path("amount").asLong(),
                response.path("currency").asText(),
                fingerprint);
    }

    private JsonNode send(String method, String url, Map<String, Object> payload) {
        String credentials = properties.keyId() + ":" + properties.keySecret();
        String authorization = "Basic " + Base64.getEncoder()
                .encodeToString(credentials.getBytes(StandardCharsets.UTF_8));

        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", authorization)
                .header("Accept", "application/json");
        if (payload == null) {
            requestBuilder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            try {
                requestBuilder.header("Content-Type", "application/json")
                        .method(method, HttpRequest.BodyPublishers.ofString(
                                objectMapper.writeValueAsString(payload), StandardCharsets.UTF_8));
            } catch (JacksonException exception) {
                throw new RazorpayGatewayException("Could not prepare the Razorpay request", exception);
            }
        }

        try {
            HttpResponse<String> response = httpClient.send(
                    requestBuilder.build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new RazorpayGatewayException(
                        "Razorpay request failed with HTTP " + response.statusCode());
            }
            return objectMapper.readTree(response.body());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new RazorpayGatewayException("Razorpay request was interrupted", exception);
        } catch (IOException exception) {
            throw new RazorpayGatewayException("Could not communicate with Razorpay", exception);
        }
    }

    public record RazorpayOrder(String id, long amount, String currency, String checkoutFingerprint) {
        public RazorpayOrder(String id, long amount, String currency) {
            this(id, amount, currency, null);
        }
    }
}
