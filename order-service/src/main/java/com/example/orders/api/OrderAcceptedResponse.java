package com.example.orders.api;

public record OrderAcceptedResponse(
        String orderId,
        String processInstanceKey,
        String status,
        String message
) {
}
