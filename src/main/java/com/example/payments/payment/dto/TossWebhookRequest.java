package com.example.payments.payment.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import com.fasterxml.jackson.annotation.JsonFormat;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class TossWebhookRequest {

    private String eventId;
    private String eventType;
    private LocalDateTime createdAt;
    private WebhookData data;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class WebhookData {
        private String paymentKey;
        private String orderId; // This is our tossOrderId
        private String status; // Payment status from Toss (e.g., DONE, CANCELED)
    }
}
