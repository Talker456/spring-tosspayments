package com.example.payments.payment.controller;

import com.example.payments.payment.dto.TossWebhookRequest;
import com.example.payments.payment.service.WebhookService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/toss")
@RequiredArgsConstructor
@Slf4j
public class WebhookController {

    private final WebhookService webhookService;

    // TODO: Implement webhook signature verification for security
    @PostMapping("/webhook")
    public ResponseEntity<Void> handleTossWebhook(@RequestBody TossWebhookRequest request) {
        log.info("Received Toss Webhook: eventType={}, orderId={}", request.getEventType(), request.getData().getOrderId());
        webhookService.processWebhook(request);
        return new ResponseEntity<>(HttpStatus.OK);
    }
}
