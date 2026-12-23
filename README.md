# Camunda 8.9 + Java Spring Boot: Job Workers and Human Tasks

A small, runnable learning project showing how two independent Spring Boot applications use Camunda 8.9 to orchestrate an order workflow:

- **Order Service** — exposes `POST /api/orders`, deploys the BPMN process and linked Camunda Form, and starts a process instance.
- **Job Worker** — handles the `validate-order` and `process-order` service-task jobs.
- **Tasklist** — lets a human approver review a valid order and choose Approve or Reject.
- **Operate** — lets you inspect process instances, job retries, and incidents.

The two Java applications communicate with Camunda, not directly with each other.

## Architecture

```mermaid
flowchart TD
  A[Postman / Client] -->|POST /api/orders| B[Order Service :8081]
  B -->|Start process| C[Camunda 8.9 / Zeebe]
  C --> D[Validate order job]
  D <-->|gRPC| E[Job Worker]
  D --> F{isValid?}
  F -->|No| R[Order rejected]
  F -->|Yes| H[Human review User Task]
  H <-->|Task completion| T[Camunda Tasklist]
  H --> G{reviewDecision?}
  G -->|APPROVE| P[Process order job]
  P <-->|gRPC| E
  P --> S[Order completed]
  G -->|REJECT| R
  C -. monitoring .-> O[Camunda Operate]
```

## Technology versions

- Java 21
- Spring Boot 3.5.9
- Camunda Spring Boot Starter 8.9.26 (`camunda-spring-boot-3-starter`)
- Camunda 8.9 Self-Managed Docker Compose distribution
- Maven

The Spring Boot 3 starter is intentional: Camunda 8.9 provides a dedicated starter compatible with Spring Boot 3.5.x. The older Spring Zeebe SDK is not used.

## Prerequisites

- JDK 21
- Maven 3.9+
- Docker Desktop / Docker Engine
- Docker Compose v2.24.0+
- `curl` and `unzip` (used by the Camunda bootstrap script)

## 1. Start Camunda 8.9

From the repository root:

```bash
./scripts/start-camunda.sh
```

The script downloads the official Camunda 8.9 Docker Compose distribution from the Camunda Distributions release and starts its lightweight configuration. The official distribution contains the required `.env`, configuration files, and Compose file; it is kept outside the Git repository under `.camunda-distribution/`.

Wait for the containers to become healthy. The first startup can take several minutes.

| Component | URL |
|---|---|
| Tasklist | http://localhost:8080/tasklist |
| Operate | http://localhost:8080/operate |
| Orchestration REST API | http://localhost:8080/v2 |
| Zeebe gRPC Gateway | localhost:26500 |

Local UI credentials: `demo` / `demo`.

The lightweight distribution exposes the local development APIs without authentication by default. Do not use this development configuration as a production security model.

## 2. Build both applications

```bash
mvn clean verify
```

## 3. Start the Order Service

In terminal 1:

```bash
mvn -pl order-service spring-boot:run
```

On startup, the Order Service deploys both `order-process.bpmn` and `order-review.form` in one deployment. This is important because the BPMN User Task references the form with `bindingType="deployment"`.

The REST API listens on port `8081`.

## 4. Start the Job Worker

In terminal 2:

```bash
mvn -pl job-worker spring-boot:run
```

The worker registers two job handlers:

- `validate-order`
- `process-order`

Both Java applications are configured to prefer gRPC for Camunda communication (`prefer-rest-over-grpc: false`). The Camunda client still supports REST for API operations that require it.

## 5. Test the successful approval path

You can import `postman/Order-Workflow.postman_collection.json` into Postman. It includes the happy path, business rejection, and technical-failure requests.

Send this request:

```bash
curl -i -X POST http://localhost:8081/api/orders \
  -H 'Content-Type: application/json' \
  -d '{"orderId":"ORD-101","amount":2500.00}'
```

Expected response: HTTP `202 Accepted`, with a `processInstanceKey`.

The workflow then:

1. Executes `validate-order` in the Job Worker.
2. Returns `isValid=true` and `validationMessage` to Camunda.
3. Creates the `Review order in Tasklist` User Task.
4. Waits for a human decision.

Open Tasklist at http://localhost:8080/tasklist and sign in as `demo` / `demo`. Open the order review task, choose **Approve order**, add an optional comment, and complete the task.

Camunda evaluates `reviewDecision`. If it is `APPROVE`, it creates the `process-order` job. The Job Worker completes it and the process reaches `Order completed`.

## 6. Test business rejection

The REST API validates that the amount is present, while the Job Worker owns the business rule that the amount must be greater than zero. Send:

```json
{
  "orderId": "ORD-102",
  "amount": -500.00
}
```

The worker returns `isValid=false`; Camunda follows the default invalid-order path to `Order rejected` without creating a Tasklist approval task. The REST layer still checks that required fields are present; the workflow worker applies the business validation rule.

## 7. Test human rejection

Create another valid order, open its task in Tasklist, select **Reject order**, add a comment, and complete the task. Camunda follows the rejection branch and ends the process as `Order rejected`.

## 8. Test technical failure and retries

Use an order ID beginning with `TECH-FAIL`:

```bash
curl -i -X POST http://localhost:8081/api/orders \
  -H 'Content-Type: application/json' \
  -d '{"orderId":"TECH-FAIL-103","amount":2500.00}'
```

Approve the task in Tasklist. The `process-order` worker intentionally throws an exception to simulate a downstream technical outage. The BPMN service task is configured with `retries="3"`; the worker uses a five-second retry backoff. After retries are exhausted, inspect the incident in Operate.

This is deliberately different from business rejection:

- Invalid order → return `isValid=false` and take a BPMN rejection path.
- Temporary technical problem → fail the job so Camunda can retry it.
- Retries exhausted → incident for investigation.

## 9. Run the worker unit tests

```bash
mvn -pl job-worker test
```

The tests cover valid input, invalid business data, successful processing, and the simulated technical exception.

## Stop Camunda

```bash
./scripts/stop-camunda.sh
```

This stops the Compose services but keeps volumes. To delete local Camunda data as well, use the official distribution directory and run `docker compose down -v` there. **The `-v` option deletes process data and local users.**

## Project layout

```text
camunda-8-java-job-worker-demo/
├── article/
│   └── hashnode-article.md
├── job-worker/
│   ├── src/main/java/com/example/worker/
│   ├── src/main/resources/application.yml
│   └── src/test/java/com/example/worker/
├── postman/
│   └── Order-Workflow.postman_collection.json
├── order-service/
│   ├── src/main/java/com/example/orders/
│   └── src/main/resources/
│       ├── application.yml
│       ├── order-process.bpmn
│       └── order-review.form
├── scripts/
│   ├── start-camunda.sh
│   └── stop-camunda.sh
└── pom.xml
```

## Notes

- This is a local learning/demo setup, not a production deployment.
- The Tasklist assignee is `demo`, matching the default local user in the lightweight distribution. Change the BPMN assignment to match your configured user in another environment.
- The process and form are deployed together from the Order Service. If you deploy them manually, ensure the form is deployed with the BPMN because the form uses deployment binding.
- No external database or custom frontend is required for this demo.

## Official references

- [Camunda Spring Boot Starter 8.9](https://docs.camunda.io/docs/8.9/apis-tools/camunda-spring-boot-starter/getting-started/)
- [Spring Boot Starter configuration](https://docs.camunda.io/docs/8.9/apis-tools/camunda-spring-boot-starter/configuration/)
- [Camunda 8.9 User Tasks](https://docs.camunda.io/docs/8.9/components/modeler/bpmn/user-tasks/)
- [Camunda 8.9 Tasklist](https://docs.camunda.io/docs/8.9/components/tasklist/userguide/using-tasklist/)
- [Camunda 8.9 Docker Compose](https://docs.camunda.io/docs/8.9/self-managed/quickstart/developer-quickstart/docker-compose/)
