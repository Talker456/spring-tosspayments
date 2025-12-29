package com.example.payments.payment.controller;

import com.example.payments.payment.domain.Payment;
import com.example.payments.payment.dto.TossPaymentResponse;
import com.example.payments.payment.service.PaymentHistoryService;
import com.example.payments.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Slf4j
public class PaymentHistoryController {

    private final PaymentHistoryService paymentHistoryService;
    private final UserRepository userRepository;

    @GetMapping("/history")
    public ResponseEntity<List<Payment>> getPaymentHistory() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String userEmail = authentication.getName();
        Long userId = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found"))
                .getId();

        log.info("Fetching payment history for userId: {}", userId);
        List<Payment> paymentHistory = paymentHistoryService.findPaymentsByUserId(userId);
        return ResponseEntity.ok(paymentHistory);
    }

    @GetMapping("/{paymentKey}")
    public Mono<ResponseEntity<TossPaymentResponse>> getPaymentDetails(@PathVariable String paymentKey) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String userEmail = authentication.getName();
        Long userId = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found"))
                .getId();

        log.info("Fetching payment details for paymentKey: {} by userId: {}", paymentKey, userId);
        return paymentHistoryService.getPaymentDetailsFromToss(paymentKey, userId)
                .map(ResponseEntity::ok)
                .onErrorResume(IllegalArgumentException.class, e -> {
                    log.warn("Access denied for paymentKey {}: {}", paymentKey, e.getMessage());
                    return Mono.just(ResponseEntity.status(403).build()); // Forbidden
                });
    }
}
