package com.example.orders.api;

import io.camunda.client.CamundaClient;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private static final String PROCESS_ID = "order-processing";

    private final CamundaClient camundaClient;

    public OrderController(CamundaClient camundaClient) {
        this.camundaClient = camundaClient;
    }

    @PostMapping
    public ResponseEntity<OrderAcceptedResponse> createOrder(
            @Valid @RequestBody OrderRequest request) {

        Map<String, Object> variables = Map.of(
                "orderId", request.orderId(),
                "amount", request.amount()
        );

        var processInstance = camundaClient.newCreateInstanceCommand()
                .bpmnProcessId(PROCESS_ID)
                .latestVersion()
                .variables(variables)
                .execute();

        var response = new OrderAcceptedResponse(
                request.orderId(),
                Long.toString(processInstance.getProcessInstanceKey()),
                "ACCEPTED",
                "Order workflow started. Check Tasklist if human approval is required."
        );

        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }
}
