package com.example.payments.payment.toss;

import com.example.payments.payment.dto.PaymentCancelRequest;
import com.example.payments.payment.dto.TossApproveResponse;
import com.example.payments.payment.dto.TossPaymentResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

@Component
@Slf4j
public class TossPaymentsClient {

    private final WebClient webClient;
    private final String secretKey;

    public TossPaymentsClient(WebClient.Builder webClientBuilder, @Value("${toss.secretKey}") String secretKey) {
        this.secretKey = secretKey;
        String encodedSecretKey = Base64.getEncoder().encodeToString((secretKey + ":").getBytes(StandardCharsets.UTF_8));

        this.webClient = webClientBuilder.baseUrl("https://api.tosspayments.com/v1")
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Basic " + encodedSecretKey)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    public Mono<TossApproveResponse> confirmPayment(String paymentKey, String orderId, String amount) {
        Map<String, Object> body = Map.of(
                "paymentKey", paymentKey,
                "orderId", orderId,
                "amount", Integer.parseInt(amount) // Toss API expects amount as integer
        );

        log.info("Requesting Toss payment confirmation for paymentKey: {}, orderId: {}, amount: {}", paymentKey, orderId, amount);

        return webClient.post()
                .uri("/payments/confirm")
                .bodyValue(body)
                .retrieve()
                .bodyToMono(TossApproveResponse.class)
                .doOnSuccess(response -> log.info("Toss payment confirmation successful for orderId: {}", orderId))
                .doOnError(e -> log.error("Toss payment confirmation failed for orderId: {}: {}", orderId, e.getMessage()));
    }

    public Mono<TossPaymentResponse> getPaymentByPaymentKey(String paymentKey) {
        log.info("Requesting Toss payment details for paymentKey: {}", paymentKey);

        return webClient.get()
                .uri("/payments/" + paymentKey)
                .retrieve()
                .bodyToMono(TossPaymentResponse.class)
                .doOnSuccess(response -> log.info("Successfully retrieved payment details for paymentKey: {}", paymentKey))
                .doOnError(e -> log.error("Failed to retrieve payment details for paymentKey: {}: {}", paymentKey, e.getMessage()));
    }

    public Mono<TossPaymentResponse> cancelPayment(String paymentKey, PaymentCancelRequest cancelRequest) {
        String idempotencyKey = UUID.randomUUID().toString();
        log.info("Requesting Toss payment cancellation for paymentKey: {} with reason: {}", paymentKey, cancelRequest.getCancelReason());

        return webClient.post()
                .uri("/payments/" + paymentKey + "/cancel")
                .header("Idempotency-Key", idempotencyKey)
                .bodyValue(cancelRequest)
                .retrieve()
                .bodyToMono(TossPaymentResponse.class)
                .doOnSuccess(response -> log.info("Successfully cancelled payment for paymentKey: {}", paymentKey))
                .doOnError(e -> log.error("Failed to cancel payment for paymentKey: {}: {}", paymentKey, e.getMessage()));
    }
}
