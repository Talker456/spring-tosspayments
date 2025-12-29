package com.example.payments.order.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderCreateResponse {
    private Long orderId;
    private Long productId;
    private Integer quantity;
    private String orderStatus;
    private String tossOrderId; // New field for unique Toss Order ID
    private String orderName;   // New field for product name
    private BigDecimal amount;  // New field for total order amount
}
