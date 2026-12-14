package com.payguard.payments.order;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateOrderRequest(
        @NotBlank @Size(max = 80) String customerRef,
        @NotNull @DecimalMin("0.01") BigDecimal total,
        @NotBlank @Size(min = 3, max = 3) String currency) {
}
