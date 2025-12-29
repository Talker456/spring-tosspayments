package com.example.payments.payment.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@JsonIgnoreProperties(ignoreUnknown = true)
public class TossPaymentResponse {
    private String mId;
    private String lastTransactionKey;
    private String paymentKey;
    private String orderId;
    private String orderName;
    private String status;
    private OffsetDateTime requestedAt;
    private OffsetDateTime approvedAt;
    private BigDecimal totalAmount;
    private BigDecimal balanceAmount;
    private BigDecimal suppliedAmount;
    private BigDecimal vat;
    private String method;
    private String currency;
    private Card card;
    private Receipt receipt;
    private java.util.List<Cancel> cancels;

    @Data
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Card {
        private String issuerCode;
        private String number;
        private int installmentPlanMonths;
        private String cardType;
        private String ownerType;
        private BigDecimal amount;
    }

    @Data
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Receipt {
        private String url;
    }

    @Data
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Cancel {
        private BigDecimal cancelAmount;
        private String cancelReason;
        private String transactionKey;
        private OffsetDateTime canceledAt;
    }
}
