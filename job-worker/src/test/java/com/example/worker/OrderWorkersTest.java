package com.example.worker;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class OrderWorkersTest {

    @Test
    void validOrderReturnsTrue() {
        Map<String, Object> result = OrderRules.validateOrder("ORD-101", new BigDecimal("2500.00"));

        assertEquals(Boolean.TRUE, result.get("isValid"));
        assertEquals("Order validation successful", result.get("validationMessage"));
    }

    @Test
    void nonPositiveAmountReturnsFalse() {
        Map<String, Object> result = OrderRules.validateOrder("ORD-102", new BigDecimal("-500.00"));

        assertEquals(Boolean.FALSE, result.get("isValid"));
        assertTrue(result.get("validationMessage").toString().contains("greater than zero"));
    }

    @Test
    void normalOrderIsProcessed() {
        Map<String, Object> result = OrderRules.processOrder("ORD-103", new BigDecimal("100.00"));

        assertEquals("COMPLETED", result.get("orderStatus"));
    }

    @Test
    void technicalFailureIsReportedAsExceptionForCamundaRetry() {
        assertThrows(IllegalStateException.class,
                () -> OrderRules.processOrder("TECH-FAIL-104", new BigDecimal("100.00")));
    }
}
