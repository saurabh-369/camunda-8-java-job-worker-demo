package com.example.worker;

import java.math.BigDecimal;
import java.util.Map;

/** Pure business rules kept separate from the Camunda adapter annotations. */
public final class OrderRules {

    private OrderRules() {
    }

    public static Map<String, Object> validateOrder(String orderId, BigDecimal amount) {
        boolean valid = orderId != null
                && !orderId.isBlank()
                && amount != null
                && amount.compareTo(BigDecimal.ZERO) > 0;

        String message = valid
                ? "Order validation successful"
                : "Order ID is required and amount must be greater than zero";

        return Map.of(
                "isValid", valid,
                "validationMessage", message
        );
    }

    public static Map<String, Object> processOrder(String orderId, BigDecimal amount) {
        // Test hook: this ID intentionally simulates a downstream technical outage.
        if (orderId != null && orderId.startsWith("TECH-FAIL")) {
            throw new IllegalStateException("Simulated payment service unavailable");
        }

        return Map.of(
                "orderStatus", "COMPLETED",
                "processingMessage", "Order processed successfully"
        );
    }
}
