package com.example.payments.payment.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true) // Ignore unknown fields from Toss API response
public class TossApproveResponse {
    private String mId;
    private String version;
    private String paymentKey;
    private String orderId; // This is our tossOrderId
    private String orderName;
    private String status; // Payment status from Toss (e.g., DONE)
    private OffsetDateTime requestedAt;
    private OffsetDateTime approvedAt;
    private BigDecimal totalAmount; // Total amount approved by Toss
    private String method; // Payment method (카드, 가상계좌, etc.)
    // Add other fields as needed, e.g., card, virtualAccount, transfer, mobilePhone, giftCertificate
}
