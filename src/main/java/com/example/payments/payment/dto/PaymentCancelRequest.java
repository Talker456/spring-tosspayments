package com.example.payments.payment.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentCancelRequest {
    @NotBlank(message = "Cancel reason cannot be blank")
    private String cancelReason;

    private BigDecimal cancelAmount; // Optional for partial cancellation
}
