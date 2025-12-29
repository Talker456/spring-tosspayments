package com.example.payments.payment.service;

import com.example.payments.payment.domain.Payment;
import com.example.payments.payment.dto.TossPaymentResponse;
import com.example.payments.payment.repository.PaymentRepository;
import com.example.payments.payment.toss.TossPaymentsClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentHistoryService {

    private final PaymentRepository paymentRepository;
    private final TossPaymentsClient tossPaymentsClient;

    public List<Payment> findPaymentsByUserId(Long userId) {
        log.info("Fetching payment history for userId: {}", userId);
        return paymentRepository.findAllByUserId(userId);
    }

    public Mono<TossPaymentResponse> getPaymentDetailsFromToss(String paymentKey, Long userId) {
        log.info("Fetching payment details from Toss for paymentKey: {} by userId: {}", paymentKey, userId);
        // First, verify that the payment belongs to the user by checking our local DB
        return Mono.fromCallable(() -> paymentRepository.findAllByUserId(userId)
                        .stream()
                        .filter(payment -> payment.getPaymentKey().equals(paymentKey))
                        .findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Payment with key " + paymentKey + " not found for user " + userId)))
                .flatMap(payment -> tossPaymentsClient.getPaymentByPaymentKey(paymentKey));
    }
}
