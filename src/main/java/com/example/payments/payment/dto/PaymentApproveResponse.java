package com.example.payments.payment.dto;

import com.example.payments.order.domain.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentApproveResponse {
    private Long orderId;
    private String tossOrderId;
    private BigDecimal totalAmount;
    private OrderStatus orderStatus;
    private String paymentKey;
    private String paymentMethod;
    private OffsetDateTime approvedAt;
}
