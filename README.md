# ms-trazadabilidad

Service for recording and reading order transitions. Requires Java 21. The Gradle wrapper runs the service and tests. Swagger UI is available locally at http://localhost:8087/swagger-ui/index.html.

## DynamoDB Local

Start DynamoDB Local and use the AWS CLI against its loopback address. With a local Compose file defining the dynamodb service, run docker compose up -d dynamodb. For a fresh checkout without local Compose settings, start an in-memory instance with:

```powershell
docker run -d --name hu18-dynamodb -p 127.0.0.1:8000:8000 amazon/dynamodb-local:latest -jar DynamoDBLocal.jar -inMemory -sharedDb
```

Use local placeholder credentials and a shared DB. The application uses port 8087 and connects by default to port 8000, region us-east-1 and table order_traceability.

```powershell
docker compose up -d dynamodb
$env:AWS_ACCESS_KEY_ID = 'local'
$env:AWS_SECRET_ACCESS_KEY = 'local'
$env:AWS_DEFAULT_REGION = 'us-east-1'
$endpoint = 'http://localhost:8000'
$table = 'order_traceability'
aws dynamodb describe-table --endpoint-url $endpoint --table-name $table
```

For a new database, create the HU17 base table only if DescribeTable returns ResourceNotFoundException.

```powershell
aws dynamodb create-table --endpoint-url $endpoint --table-name $table --billing-mode PAY_PER_REQUEST --attribute-definitions AttributeName=orderId,AttributeType=N AttributeName=eventId,AttributeType=S --key-schema AttributeName=orderId,KeyType=HASH AttributeName=eventId,KeyType=RANGE
```

For both new and existing on-demand tables, add the HU18 index once if DescribeTable shows that it is absent. Run from this repository so the CLI can read the JSON file.

```powershell
aws dynamodb update-table --endpoint-url $endpoint --table-name $table --attribute-definitions AttributeName=restaurantId,AttributeType=N --global-secondary-index-updates file://docker/dynamodb/restaurant-index.json
aws dynamodb describe-table --endpoint-url $endpoint --table-name $table --query "Table.GlobalSecondaryIndexes[?IndexName=='restaurantId-index'].IndexStatus"
```

For a provisioned table, specify ProvisionedThroughput on the Create entry with capacities appropriate for the workload. Wait for the index status ACTIVE before enabling restaurant queries. DynamoDB indexes existing events with a numeric restaurantId. The migration preserves the table's orderId/eventId key and the conditional write used for idempotency. The GSI uses eventually consistent reads and the adapter follows all result pages. An index being unavailable fails the query. Recently published events can be temporarily absent while the outbox or index catches up.

Set INTERNAL_TRACEABILITY_SERVICE_TOKEN to the same secret configured in Plazoleta, and keep this service on an internal listener or network. DYNAMODB_ENDPOINT, DYNAMODB_REGION and DYNAMODB_TABLE_NAME remain optional.

```powershell
.\gradlew.bat bootRun
.\gradlew.bat clean test jacocoTestReport
```

The container integration fixture creates its own table and GSI. For a Docker-free calculation check, run .\gradlew.bat test --tests '*RestaurantEfficiencyUseCaseTest'.

## Internal API

Both query endpoints require X-Service-Token. Plazoleta validates the caller's role and restaurant ownership before making an efficiency request. For customer history, Plazoleta forwards the customer ID from the JWT subject.

```powershell
$headers = @{ 'X-Service-Token' = $env:INTERNAL_TRACEABILITY_SERVICE_TOKEN }
Invoke-RestMethod 'http://localhost:8087/internal/traceability/restaurants/12/efficiency' -Headers $headers
Invoke-RestMethod 'http://localhost:8087/internal/traceability/orders/44?customerId=51' -Headers $headers
```

An empty restaurant returns HTTP 200 with {"restaurantId":12,"totalDeliveredOrders":0,"averageOrderDurationSeconds":null,"orders":[],"employees":[]}. An unknown order or one owned by another customer returns 404. An invalid ID returns 400, and a missing or invalid token returns 401.

### Calculation

- Histories use the original occurredAt time and are grouped by order. Ties use lifecycle order, then event ID. The final observed transition determines the current state.
- A delivered order contributes to delivery counts as soon as DELIVERED is its last observed state. A total duration requires the complete chronological PENDING → IN_PREPARATION → READY → DELIVERED history.
- Preparation requires one IN_PREPARATION and one READY in chronological order for the observed employee. Active orders can include observed preparation, while employee averages use only delivered orders.
- Employee summaries group by employee ID from the delivered event and use the latest observed email for that employee within the restaurant. Summaries are ordered by ascending average total duration, with unknown averages last and employee ID breaking ties.
- Durations truncate fractional seconds. Averages are arithmetic means of the available durations in seconds and keep their decimal precision. Null means unavailable. A duration of zero is valid. Counts use observed deliveries, so a count can exceed the number of samples in an average.
- CANCELLED and active orders appear in the timeline and contribute to neither delivery counts nor averages. Orders predating the V7 outbox migration have only the events actually captured. Customer identifiers and emails are absent from the read responses.

