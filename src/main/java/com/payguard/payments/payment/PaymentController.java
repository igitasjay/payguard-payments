package com.payguard.payments.payment;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders/{orderId}/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /** 201 when the charge is captured, 402 when the card is declined. */
    @PostMapping
    public ResponseEntity<PaymentResponse> pay(@PathVariable Long orderId, @Valid @RequestBody PayRequest request) {
        PaymentResponse payment = paymentService.pay(orderId, request);
        HttpStatus status = payment.status() == PaymentStatus.CAPTURED ? HttpStatus.CREATED : HttpStatus.PAYMENT_REQUIRED;
        return ResponseEntity.status(status).body(payment);
    }

    @GetMapping
    public List<PaymentResponse> list(@PathVariable Long orderId) {
        return paymentService.paymentsFor(orderId);
    }
}
