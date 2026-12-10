package payments.paypal.client;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;


import lombok.extern.slf4j.Slf4j;
import payments.paypal.config.PaypalConfig;
import payments.paypal.dto.*;
import tools.jackson.databind.ObjectMapper;

import static payments.paypal.client.PayPalEndpoints.*;

@Component
@Slf4j
public class PayPalHttpClient {
    private final HttpClient httpClient;
    private final PaypalConfig paypalConfig;
    private final ObjectMapper objectMapper;

    public PayPalHttpClient(PaypalConfig paypalConfig, ObjectMapper objectMapper) {
        this.paypalConfig = paypalConfig;
        this.objectMapper = objectMapper;
        httpClient = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
        .build();
    }

    public AccessTokenResponseDTO getAccessToken() throws Exception {
        var request = HttpRequest.newBuilder()
                .uri(URI.create(createUrl(paypalConfig.getBaseUrl(), GET_ACCESS_TOKEN)))
                .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .header(HttpHeaders.AUTHORIZATION, encodeBasicCredentials())
                .header(HttpHeaders.ACCEPT_LANGUAGE, "en_US")
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_FORM_URLENCODED_VALUE)
                .POST(HttpRequest.BodyPublishers.ofString("grant_type=client_credentials"))
                .build();
        var response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        var content = response.body();
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            log.error("PayPal OAuth token request failed with status {}: {}", response.statusCode(), content);
            throw new IllegalStateException("Failed to obtain PayPal access token (HTTP " + response.statusCode() + "): " + content);
        }
        return objectMapper.readValue(content, AccessTokenResponseDTO.class);
    }

    public OrderResponseDTO createOrder(OrderDTO orderDTO) throws Exception {
        var accessTokenDto = getAccessToken();
        var payload = objectMapper.writeValueAsString(orderDTO);

        var request = HttpRequest.newBuilder()
                .uri(URI.create(createUrl(paypalConfig.getBaseUrl(), ORDER_CHECKOUT)))
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessTokenDto.getAccessToken())
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();
        var response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        var content = response.body();
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            log.error("PayPal createOrder request failed with status {}: {}", response.statusCode(), content);
            throw new IllegalStateException("Failed to create PayPal order (HTTP " + response.statusCode() + "): " + content);
        }
        return objectMapper.readValue(content, OrderResponseDTO.class);

    }

    public AuthorizeOrderResponseDTO authorizeOrder(String orderId) throws Exception {
        var accessTokenDto = getAccessToken();

        var request = HttpRequest.newBuilder()
                .uri(URI.create(createUrl(paypalConfig.getBaseUrl(), AUTHORIZE_ORDER, orderId)))
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessTokenDto.getAccessToken())
                .POST(HttpRequest.BodyPublishers.ofString("{}"))
                .build();
        var response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        var content = response.body();
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            log.error("PayPal authorizeOrder request failed for orderId {} with status {}: {}", orderId, response.statusCode(), content);
            throw new IllegalStateException("Failed to authorize PayPal order (HTTP " + response.statusCode() + "): " + content);
        }
        return objectMapper.readValue(content, AuthorizeOrderResponseDTO.class);
    }

    public CaptureResponseDTO captureAuthorization(String authorizationId) throws Exception {
        var accessTokenDto = getAccessToken();
        var payload = objectMapper.writeValueAsString(
                CaptureRequestDTO.builder().finalCapture(true).build()
        );

        var request = HttpRequest.newBuilder()
                .uri(URI.create(createUrl(paypalConfig.getBaseUrl(), CAPTURE_AUTHORIZATION, authorizationId)))
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessTokenDto.getAccessToken())
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();
        var response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        var content = response.body();
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            log.error("PayPal captureAuthorization request failed for authorizationId {} with status {}: {}", authorizationId, response.statusCode(), content);
            throw new IllegalStateException("Failed to capture PayPal authorization (HTTP " + response.statusCode() + "): " + content);
        }
        return objectMapper.readValue(content, CaptureResponseDTO.class);
    }

    private String encodeBasicCredentials() {
        var input = paypalConfig.getClientId() + ":" + paypalConfig.getSecret();
        return "Basic " + Base64.getEncoder().encodeToString(input.getBytes(StandardCharsets.UTF_8));
    }


}