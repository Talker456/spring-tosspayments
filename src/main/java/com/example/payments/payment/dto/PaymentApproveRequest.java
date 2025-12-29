package com.example.payments.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentApproveRequest {
    @NotBlank(message = "Payment Key cannot be blank")
    private String paymentKey;

    @NotBlank(message = "Order ID cannot be blank")
    private String orderId; // This is our tossOrderId

    @NotNull(message = "Amount cannot be null")
    private BigDecimal amount;
}
