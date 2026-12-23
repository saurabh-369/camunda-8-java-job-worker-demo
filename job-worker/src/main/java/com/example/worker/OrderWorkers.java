package com.example.worker;

import io.camunda.spring.client.annotation.JobWorker;
import io.camunda.spring.client.annotation.Variable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

@Component
public class OrderWorkers {

    private static final Logger log = LoggerFactory.getLogger(OrderWorkers.class);

    @JobWorker(type = "validate-order")
    public Map<String, Object> validateOrder(
            @Variable String orderId,
            @Variable BigDecimal amount) {

        Map<String, Object> result = OrderRules.validateOrder(orderId, amount);
        log.info("Validation result for order {}: {}", orderId, result.get("isValid"));
        return result;
    }

    @JobWorker(type = "process-order", retryBackoff = 5000L)
    public Map<String, Object> processOrder(
            @Variable String orderId,
            @Variable BigDecimal amount) {

        if (orderId != null && orderId.startsWith("TECH-FAIL")) {
            log.error("Simulated downstream technical failure for order {}", orderId);
        } else {
            log.info("Processing order {} with amount {}", orderId, amount);
        }

        return OrderRules.processOrder(orderId, amount);
    }
}
