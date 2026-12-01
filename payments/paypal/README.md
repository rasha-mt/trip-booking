# Spring Boot PayPal Authorize & Capture Service (Booking Ledger)

A Spring Boot payment microservice integrating **PayPal Orders v2** and **PayPal Payments v2** with a relational booking & transaction ledger. Designed for **service-to-service** hotel and flight booking platforms that need to **authorize (hold)** funds at booking time and **capture (collect)** funds later (e.g., at hotel check-in or flight ticketing).

---

## Table of Contents
- [How Authorize & Capture Works](#how-authorize--capture-works)
- [Architecture & Design](#architecture--design)
- [UML Diagrams](#uml-diagrams)
  - [1. Entity Relationship (ER) Diagram](#1-entity-relationship-er-diagram)
  - [2. Class Diagram](#2-class-diagram)
  - [3. Authorize Flow Sequence Diagram](#3-authorize-flow-sequence-diagram)
  - [4. Capture Flow Sequence Diagram](#4-capture-flow-sequence-diagram)
  - [5. Payment & Authorization State Machine](#5-payment--authorization-state-machine)
- [Database & Migrations](#database--migrations)
- [Configuration](#configuration)
- [API Endpoints & Usage](#api-endpoints--usage)
- [Production Roadmap & Shortcomings](ROADMAP.md)
- [Building & Testing](#building--testing)

---

## How Authorize & Capture Works

Instead of charging the buyer immediately at checkout, this service splits payment into two phases orchestrated by an upstream **Booking Service**:

1. **Authorize (Place a Hold):**
   - The Booking Service calls `POST /checkout/authorize` to create a PayPal order with `intent = AUTHORIZE`.
   - The guest approves the hold on PayPal and is redirected to `GET /checkout/success?token={paypalOrderId}`.
   - This service automatically calls PayPal `POST /v2/checkout/orders/{orderId}/authorize`, locking the hold and recording an `AUTHORIZATION` transaction (with PayPal's `authorization_id` and `expires_at`). **No money has moved yet.**
2. **Capture (Collect Funds Later):**
   - When the booking is fulfilled (check-in / ticket issuance), the Booking Service calls `POST /checkout/{paypalOrderId}/capture`.
   - This service looks up the saved `paypal_authorization_id`, calls PayPal `POST /v2/payments/authorizations/{authorizationId}/capture` (`final_capture = true`), and records a `CAPTURE` transaction with PayPal's `capture_id`. **Funds are now transferred.**

### PayPal Timing Rules
* **3-Day Honor Period (Days 0–3):** PayPal guarantees the authorized funds are held and available for capture.
* **29-Day Expiration Window (Days 4–29):** The authorization remains valid for up to 29 days (though funds are no longer guaranteed after day 3 unless reauthorized). After 29 days, the authorization expires.

---

## Architecture & Design

```text
[ External Booking Service / Guest Browser ]
                     │
                     ▼
          [ CheckoutController ] ────────► REST API: /authorize, /success, /{id}/capture
                     │
                     ▼
           [ CheckoutService ] ──────────► Business orchestration, idempotency & @Transactional
             │             │
             ▼             ▼
    [ PayPalHttpClient ] [ Repositories ]
             │                   │
             ▼                   ▼
  [ PayPal Orders v2 &    [ H2 Database ]
    Payments v2 API ]     (Managed via Flyway)
```

### Key Architectural Highlights
1. **Unidirectional `@ManyToOne` Ledger Relationship:**
   * `Transaction` owns the foreign key (`order_id`) referencing `orders(id)`.
   * A single `Order` has an append-only ledger of `Transaction` rows (first an `AUTHORIZATION` row, then a `CAPTURE` row).
2. **ACID Transactions & Idempotency (`@Transactional`):**
   * Updating `orders.paypal_order_status` and inserting the corresponding `transactions` row execute atomically.
   * Both `authorizeOrder` and `captureOrder` check for an existing transaction of that type before calling PayPal, making browser refreshes and service retries safe.
3. **Financial Precision:**
   * Uses `BigDecimal` (`DECIMAL(19, 2)`) for all monetary amounts.
4. **Booking Correlation:**
   * Tracks a customer-facing `booking_reference` (e.g., `HOTEL-ROOM-302` or auto-generated `BK-8B39F021`) and passes it to PayPal as `custom_id`.

---

## UML Diagrams

### 1. Entity Relationship (ER) Diagram

```mermaid
erDiagram
    ORDERS ||--o{ TRANSACTIONS : "1 order has many ledger events (FK order_id)"

    ORDERS {
        bigint id PK
        varchar paypal_order_id
        varchar intent "AUTHORIZE | CAPTURE"
        varchar paypal_order_status "CREATED | AUTHORIZED | COMPLETED"
        decimal total_amount
        varchar currency
        varchar booking_reference
        timestamp created_at
    }

    TRANSACTIONS {
        bigint id PK
        bigint order_id FK
        varchar transaction_type "AUTHORIZATION | CAPTURE | VOID | REFUND"
        varchar paypal_authorization_id "PayPal authorization ID"
        varchar paypal_capture_id "PayPal capture ID"
        decimal amount
        varchar currency
        varchar status "CREATED | COMPLETED | FAILED"
        varchar payment_method "PAYPAL"
        timestamp expires_at "29-day authorization expiration (UTC)"
        varchar error_message
        timestamp created_at
    }
```

---

### 2. Class Diagram

```mermaid
classDiagram
    direction TB

    class CheckoutController {
        -CheckoutService checkoutService
        +createAuthorizationOrder(OrderDTO) ResponseEntity~OrderResponseDTO~
        +paymentSuccess(String token) ResponseEntity~String~
        +captureOrder(String paypalOrderId) ResponseEntity~CaptureResponseDTO~
    }

    class CheckoutService {
        -PayPalHttpClient payPalHttpClient
        -OrderRepository orderRepository
        -TransactionRepository transactionRepository
        +createAuthorizationOrder(OrderDTO) OrderResponseDTO
        +authorizeOrder(String paypalOrderId) Transaction
        +captureOrder(String paypalOrderId) CaptureResponseDTO
    }

    class PayPalHttpClient {
        -HttpClient httpClient
        -PaypalConfig paypalConfig
        -ObjectMapper objectMapper
        +getAccessToken() AccessTokenResponseDTO
        +createOrder(OrderDTO) OrderResponseDTO
        +authorizeOrder(String orderId) AuthorizeOrderResponseDTO
        +captureAuthorization(String authorizationId) CaptureResponseDTO
        -encodeBasicCredentials() String
    }

    class OrderRepository {
        <<interface>>
        +findByPaypalOrderId(String) Optional~Order~
    }

    class TransactionRepository {
        <<interface>>
        +findByOrderId(Long) List~Transaction~
        +findByPaypalCaptureId(String) Optional~Transaction~
        +findByPaypalAuthorizationId(String) Optional~Transaction~
        +findFirstByOrderIdAndTransactionType(Long, String) Optional~Transaction~
    }

    class Order {
        -Long id
        -String paypalOrderId
        -String intent
        -String paypalOrderStatus
        -BigDecimal totalAmount
        -String currency
        -String bookingReference
        -LocalDateTime createdAt
    }

    class Transaction {
        -Long id
        -Order order
        -String transactionType
        -String paypalAuthorizationId
        -String paypalCaptureId
        -BigDecimal amount
        -String currency
        -String status
        -String paymentMethod
        -LocalDateTime expiresAt
        -String errorMessage
        -LocalDateTime createdAt
    }

    CheckoutController --> CheckoutService : delegates to
    CheckoutService --> PayPalHttpClient : calls
    CheckoutService --> OrderRepository : persists
    CheckoutService --> TransactionRepository : persists
    Transaction "*" --> "1" Order : @ManyToOne (order_id)
```

---

### 3. Authorize Flow Sequence Diagram

```mermaid
sequenceDiagram
    autonumber
    participant BookingSvc as External Booking Service
    actor Guest as Guest Browser
    participant API as CheckoutController / Service
    participant PayPal as PayPal Orders v2 API
    participant DB as H2 Ledger DB

    BookingSvc->>API: POST /checkout/authorize (OrderDTO)
    Note over API: Force intent=AUTHORIZE, set booking_reference & return_url
    API->>PayPal: POST /v2/checkout/orders
    PayPal-->>API: 201 Created (paypalOrderId, status=CREATED, approve link)
    API->>DB: INSERT orders (intent=AUTHORIZE, status=CREATED)
    API-->>BookingSvc: 200 OK (OrderResponseDTO + approve link)

    BookingSvc-->>Guest: Redirect guest to PayPal approve link
    Guest->>PayPal: Log in & approve payment hold
    PayPal-->>Guest: Redirect GET /checkout/success?token={paypalOrderId}
    Guest->>API: GET /checkout/success?token={paypalOrderId}

    Note over API: Inside @Transactional (idempotent check first)
    API->>PayPal: POST /v2/checkout/orders/{paypalOrderId}/authorize
    PayPal-->>API: 201 Created (authorization_id, status, expiration_time)
    API->>DB: UPDATE orders SET paypal_order_status = 'AUTHORIZED'
    API->>DB: INSERT transactions (type=AUTHORIZATION, paypal_authorization_id, expires_at)
    API-->>Guest: 200 OK ("Payment authorized (authorizationId: ...)")
```

---

### 4. Capture Flow Sequence Diagram

```mermaid
sequenceDiagram
    autonumber
    participant BookingSvc as External Booking Service
    participant API as CheckoutController / Service
    participant DB as H2 Ledger DB
    participant PayPal as PayPal Payments v2 API

    BookingSvc->>API: POST /checkout/{paypalOrderId}/capture
    Note over API: Inside @Transactional (idempotent check first)
    API->>DB: SELECT order by paypal_order_id
    API->>DB: SELECT AUTHORIZATION transaction (get paypal_authorization_id)
    API->>PayPal: POST /v2/payments/authorizations/{authId}/capture (final_capture=true)
    PayPal-->>API: 201 Created (capture_id, status=COMPLETED, amount)
    API->>DB: UPDATE orders SET paypal_order_status = 'COMPLETED'
    API->>DB: INSERT transactions (type=CAPTURE, paypal_authorization_id, paypal_capture_id)
    API-->>BookingSvc: 200 OK (CaptureResponseDTO)
```

---

### 5. Payment & Authorization State Machine

```mermaid
stateDiagram-v2
    [*] --> CREATED : POST /checkout/authorize<br/>(PayPal /v2/checkout/orders)
    CREATED --> AUTHORIZED : Guest approves & redirect hits GET /checkout/success<br/>(PayPal /v2/checkout/orders/{id}/authorize)
    AUTHORIZED --> COMPLETED : POST /checkout/{paypalOrderId}/capture<br/>(PayPal /v2/payments/authorizations/{authId}/capture)
    AUTHORIZED --> EXPIRED : > 29 days without capture
    COMPLETED --> [*]
    EXPIRED --> [*]
```

---

## Database & Migrations

The schema is version-controlled with **Flyway** and backed by **H2** (in-memory for development):

| Migration | File | Description |
| :--- | :--- | :--- |
| **V1** | `V1__create_orders_table.sql` | Creates `orders_seq` sequence and base `orders` table. |
| **V2** | `V2__create_transactions_and_update_orders.sql` | Adds booking columns (`total_amount`, `currency`, `booking_reference`, `created_at`) to `orders`, creates `transactions_seq`, and creates `transactions` table with FK `order_id REFERENCES orders(id)`. |
| **V3** | `V3__add_authorization_support.sql` | Adds `intent` to `orders` and adds `transaction_type`, `paypal_authorization_id`, and `expires_at` to `transactions`. |

Access the H2 Console during runtime:
* **URL:** `http://localhost:8080/h2-console`
* **JDBC URL:** `jdbc:h2:mem:testdb`
* **User:** `sa`
* **Password:** `password`

---

## Configuration

Settings are configured in `src/main/resources/application.properties`:

```properties
# Database & Flyway
spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE
spring.datasource.driverClassName=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=password
spring.jpa.open-in-view=false
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console
spring.flyway.enabled=true
spring.flyway.locations=classpath:db/migration

# PayPal Sandbox Credentials
paypal.baseUrl=https://api-m.sandbox.paypal.com
paypal.clientId=<YOUR_SANDBOX_CLIENT_ID>
paypal.secret=<YOUR_SANDBOX_SECRET>
```

---

## API Endpoints & Usage

### 1. Create Authorization Order (Booking Service → Payment Service)
* **Endpoint:** `POST /checkout/authorize`
* **Headers:** `Content-Type: application/json`
* **Request Body:**
```json
{
  "booking_reference": "HOTEL-ROOM-302",
  "purchase_units": [
    {
      "description": "Hotel Room Deluxe - 3 Nights",
      "amount": {
        "currency_code": "USD",
        "value": "150.00"
      }
    }
  ]
}
```
* **Response:**
```json
{
  "id": "5O190127TN364715T",
  "status": "CREATED",
  "links": [
    {
      "href": "https://www.sandbox.paypal.com/checkoutnow?token=5O190127TN364715T",
      "rel": "approve",
      "method": "GET"
    }
  ]
}
```

### 2. PayPal Approval Return (Auto-Authorize Hold)
* **Endpoint:** `GET /checkout/success?token=5O190127TN364715T`
* **Behavior:**
  1. Calls PayPal `POST /v2/checkout/orders/5O190127TN364715T/authorize`.
  2. Updates `orders.paypal_order_status` to `AUTHORIZED`.
  3. Inserts a `transactions` row with `transaction_type = AUTHORIZATION`, `paypal_authorization_id`, and `expires_at`.
* **Response:**
```text
Payment authorized (authorizationId: 0VF52814937998046)
```

### 3. Capture Authorized Payment Later (Booking Service → Payment Service)
* **Endpoint:** `POST /checkout/5O190127TN364715T/capture`
* **Behavior:**
  1. Looks up the `AUTHORIZATION` transaction for order `5O190127TN364715T`.
  2. Calls PayPal `POST /v2/payments/authorizations/{authorizationId}/capture` with `"final_capture": true`.
  3. Updates `orders.paypal_order_status` to `COMPLETED`.
  4. Inserts a `transactions` row with `transaction_type = CAPTURE`, `paypal_authorization_id`, and `paypal_capture_id`.
* **Response:**
```json
{
  "id": "3C679366HH251994C",
  "status": "COMPLETED",
  "amount": {
    "currency_code": "USD",
    "value": "150.00"
  },
  "final_capture": true
}
```

---

## Building & Testing

To compile and execute tests:
```bash
./mvnw clean test
```

To run the application locally:
```bash
./mvnw spring-boot:run
```
