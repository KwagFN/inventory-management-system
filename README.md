# Inventory Management System

A production-grade inventory management system built with Spring Boot, PostgreSQL, and RabbitMQ. Designed following strict DACH (Germany/Austria/Switzerland) engineering standards with focus on data integrity, concurrency control, and asynchronous event-driven architecture.

---

## Business Context

This system allows companies to manage their product inventory with full stock movement history, low-stock alerting via asynchronous messaging, and strict data validation — preventing issues like negative stock or race conditions in high-concurrency environments.

---

## Architecture

```
┌─────────────────────────────────────────────────────┐
│                    REST API Layer                    │
│         ProductController / StockController         │
└────────────────────┬────────────────────────────────┘
                     │
┌────────────────────▼────────────────────────────────┐
│                  Service Layer                       │
│         InventoryService (Pessimistic Lock)         │
└──────┬─────────────────────────────┬────────────────┘
       │                             │
┌──────▼──────┐             ┌────────▼────────┐
│  PostgreSQL  │             │    RabbitMQ     │
│  (Flyway)   │             │ inventory.events│
└─────────────┘             └────────┬────────┘
                                     │
                          ┌──────────▼──────────┐
                          │  LowStockConsumer   │
                          │  (Async Alerting)   │
                          └─────────────────────┘
```

---

## Tech Stack

| Technology | Version | Purpose |
|---|---|---|
| Java | 21 | Language |
| Spring Boot | 4.0.6 | Framework |
| PostgreSQL | 16 | Database |
| Flyway | 11.x | DB Migrations |
| RabbitMQ | 3 | Messaging |
| MapStruct | 1.5.5 | DTO Mapping |
| Testcontainers | 1.20.4 | Integration Tests |
| Docker | Latest | Infrastructure |

---

## Prerequisites

- Java 21
- Docker Desktop
- Maven (or use the included `./mvnw` wrapper)

---

## Running Locally

**1. Clone the repository:**
```bash
git clone https://github.com/your-username/inventory-management-system.git
cd inventory-management-system
```

**2. Start infrastructure containers:**
```bash
docker-compose up -d
```

**3. Run the application:**
```bash
./mvnw spring-boot:run
```

**4. Access:**
- API: `http://localhost:8080`
- RabbitMQ Dashboard: `http://localhost:15672` (guest/guest)

---

## API Endpoints

### Products

| Method | Endpoint | Description | Success |
|---|---|---|---|
| POST | `/api/v1/products` | Create a product | 201 Created |
| GET | `/api/v1/products` | List all products | 200 OK |
| GET | `/api/v1/products/{id}` | Get product by ID | 200 OK |

**Create product example:**
```bash
curl -X POST http://localhost:8080/api/v1/products \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Mechanical Keyboard",
    "description": "Red Switch",
    "sku": "KBD-001",
    "quantity": 10,
    "minQuantity": 3,
    "unitPrice": 299.99
  }'
```

### Stock Movements

| Method | Endpoint | Description | Success |
|---|---|---|---|
| POST | `/api/v1/stock/movements` | Process movement | 201 Created |
| GET | `/api/v1/stock/movements/{productId}` | Get history | 200 OK |

**Process outgoing movement:**
```bash
curl -X POST http://localhost:8080/api/v1/stock/movements \
  -H "Content-Type: application/json" \
  -d '{
    "productId": "your-product-uuid",
    "movementType": "OUTGOING",
    "quantity": 5,
    "reason": "Sale"
  }'
```

---

## Error Responses (RFC 7807)

All errors follow the Problem Details standard:

```json
{
  "type": "https://api.dachtech.com/errors/insufficient-stock",
  "title": "Insufficient Stock",
  "status": 422,
  "detail": "Insufficient stock. Requested: 99, Available: 3"
}
```

| Status | Title | Trigger |
|---|---|---|
| 400 | Validation Error | Invalid request fields |
| 404 | Product Not Found | Product ID not found |
| 422 | Insufficient Stock | Outgoing > available |

---

## Testing Concurrency (Race Condition)

The system uses **Pessimistic Locking** to prevent two simultaneous requests from consuming the last item in stock. To test this manually, send two parallel requests with a product that has only 1 unit:

```bash
# Terminal 1
curl -X POST http://localhost:8080/api/v1/stock/movements \
  -H "Content-Type: application/json" \
  -d '{"productId":"uuid","movementType":"OUTGOING","quantity":1,"reason":"Test"}'

# Terminal 2 (same time)
curl -X POST http://localhost:8080/api/v1/stock/movements \
  -H "Content-Type: application/json" \
  -d '{"productId":"uuid","movementType":"OUTGOING","quantity":1,"reason":"Test"}'
```

One request will succeed with `201 Created` and the other will return `422 Unprocessable Entity`.

---

## Running Tests

```bash
# Unit tests only
./mvnw test -Dtest=InventoryServiceTest

# Integration tests (requires Docker)
./mvnw test -Dtest=InventoryIntegrationTest

# All tests
./mvnw test
```

---

## Low Stock Alert Flow

When an outgoing movement causes the stock to drop below `minQuantity`, an event is automatically published to RabbitMQ:

1. `POST /api/v1/stock/movements` is called
2. `InventoryService` processes the movement
3. If `quantity <= minQuantity`, a `LowStockEvent` is published to `inventory.events` exchange
4. `LowStockAlertConsumer` receives the event asynchronously and logs the alert

```
⚠️  LOW STOCK ALERT
   Product  : Mechanical Keyboard (SKU: KBD-001)
   Current  : 1 units
   Minimum  : 3 units
   Action   : Supplier must be contacted immediately!
```

---

## Project Structure

```
src/
├── main/java/inventory_management_system/
│   ├── config/          # RabbitMQ configuration
│   ├── controller/      # REST controllers + exception handler
│   ├── domain/model/    # JPA entities
│   ├── dto/             # Request/Response records + events
│   ├── exception/       # Custom business exceptions
│   ├── mapper/          # MapStruct mappers
│   ├── messaging/       # RabbitMQ consumer
│   ├── repository/      # Spring Data JPA repositories
│   └── service/         # Business logic
└── main/resources/
    ├── db/migration/    # Flyway SQL migrations
    └── application.yml  # Application configuration
```

---

## License

MIT