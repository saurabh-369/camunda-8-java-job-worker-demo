package com.example.orders.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record OrderRequest(
        @NotBlank(message = "orderId is required")
        String orderId,

        @NotNull(message = "amount is required")
        BigDecimal amount
) {
}
