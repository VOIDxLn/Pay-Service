# 💳 Payment Service — Microservicio de Pagos Asíncronos

Microservicio de facturación y pagos construido con **Java 21**, **Spring Boot 3**, **Arquitectura Hexagonal** y procesamiento asíncrono vía **RabbitMQ**.

---

## 🏗️ Arquitectura

```
┌──────────────────────────────────────────────────────────────┐
│  INFRAESTRUCTURA (Adapters)                                   │
│  ┌────────────────────────────────────────────────────────┐  │
│  │  APLICACIÓN (Use Cases / Services)                     │  │
│  │  ┌──────────────────────────────────────────────────┐  │  │
│  │  │  DOMINIO (Entities, Ports, Events, Exceptions)   │  │  │
│  │  └──────────────────────────────────────────────────┘  │  │
│  └────────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────┘

Adapters de Entrada:   REST Controllers (OrderController, PaymentController)
Adapters de Salida:    JPA Repositories, Redis Cache, RabbitMQ Publisher, Gateway Sandbox
```

---

## 🔄 Flujo Completo de Pago

```
1. POST /api/orders          → Crea Order (PENDING)
2. POST /api/payments        → Crea Payment (INITIATED) + reserva Redis + publica evento RabbitMQ
3. RabbitMQ Consumer         → Recibe evento → llama Gateway Sandbox (Resilience4j CB+Retry)
4. Gateway Sandbox           → Responde APPROVED/REJECTED (simulado con delay)
5. Consumer actualiza DB     → Payment(APPROVED/REJECTED) + Order(PAID/FAILED) + libera Redis
6. POST /api/payments/webhook → (alternativo) Gateway real notifica resultado (idempotente via Redis)
7. GET /api/orders/{id}      → Consultar estado final
```

---

## 🛠️ Stack Tecnológico

| Tecnología       | Versión   | Uso                              |
|------------------|-----------|----------------------------------|
| Java             | 21        | Virtual Threads habilitados      |
| Spring Boot      | 3.2.x     | Framework principal              |
| PostgreSQL       | 15        | Persistencia + Flyway migrations |
| RabbitMQ         | 3.12      | Eventos asíncronos + DLQ         |
| Redis            | 7         | Reservas TTL + Idempotencia      |
| Resilience4j     | 2.2       | Circuit Breaker + Retry          |
| MapStruct        | 1.5       | Mappers DTO ↔ Domain            |
| Lombok           | 1.18      | Boilerplate reduction            |
| Flyway           | -         | Migraciones versionadas          |
| SpringDoc OpenAPI| 2.5       | Swagger UI                       |
| Testcontainers   | 1.19      | Tests de integración             |

---

## 🚀 Inicio Rápido

### Con Docker Compose (recomendado)

```bash
# Clonar e iniciar todos los servicios
cd microservicio_pago_asincronico
docker-compose up -d

# Ver logs
docker-compose logs -f payment-service
```

Servicios disponibles:
- **API**: http://localhost:8080
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **RabbitMQ Management**: http://localhost:15672 (guest/guest)
- **Actuator Health**: http://localhost:8080/actuator/health

### Local (requiere PostgreSQL, Redis, RabbitMQ corriendo)

```bash
cp .env.example .env
# Editar .env con tus valores
mvn spring-boot:run
```

---

## 📡 Endpoints de la API

### Orders

| Método | Endpoint              | Descripción              | Status |
|--------|-----------------------|--------------------------|--------|
| POST   | `/api/orders`         | Crear una orden          | 201    |
| GET    | `/api/orders/{id}`    | Obtener orden por ID     | 200    |
| PUT    | `/api/orders/{id}/cancel` | Cancelar orden       | 200    |

### Payments

| Método | Endpoint                   | Descripción                    | Status |
|--------|----------------------------|--------------------------------|--------|
| POST   | `/api/payments`            | Iniciar pago (asíncrono)       | 202    |
| POST   | `/api/payments/webhook`    | Webhook de pasarela (idempotente) | 200 |
| GET    | `/api/payments/{id}`       | Consultar pago por ID          | 200    |

---

## 📋 Ejemplos de Requests

### 1. Crear Orden
```json
POST /api/orders
{
  "customerId": "550e8400-e29b-41d4-a716-446655440000",
  "totalAmount": 150.00,
  "description": "VIP Concert Ticket - Row A"
}
```

**Response 201:**
```json
{
  "id": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "customerId": "550e8400-e29b-41d4-a716-446655440000",
  "totalAmount": 150.00,
  "description": "VIP Concert Ticket - Row A",
  "status": "PENDING",
  "createdAt": "2024-01-15T10:30:00",
  "reservationExpiration": null
}
```

### 2. Iniciar Pago
```json
POST /api/payments
{
  "orderId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "customerId": "550e8400-e29b-41d4-a716-446655440000"
}
```

**Response 202:**
```json
{
  "id": "c56a4180-65aa-42ec-a945-5fd21dec0538",
  "orderId": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "paymentReference": "PAY-3FA85F64-5717-4562",
  "paymentStatus": "INITIATED",
  "createdAt": "2024-01-15T10:30:05"
}
```

### 3. Webhook de Confirmación
```json
POST /api/payments/webhook
{
  "webhookId": "whk_abc123_unique_delivery_id",
  "paymentReference": "PAY-3FA85F64-5717-4562",
  "approved": true,
  "gatewayResponse": "{\"code\":\"00\",\"message\":\"Transaction approved\"}"
}
```

### 4. Consultar Estado Final
```json
GET /api/orders/3fa85f64-5717-4562-b3fc-2c963f66afa6

Response:
{
  "status": "PAID",
  "updatedAt": "2024-01-15T10:30:07"
}
```

---

## ⚙️ Variables de Entorno

| Variable                  | Default       | Descripción                          |
|---------------------------|---------------|--------------------------------------|
| `DB_HOST`                 | localhost     | Host PostgreSQL                      |
| `DB_PORT`                 | 5432          | Puerto PostgreSQL                    |
| `DB_NAME`                 | payment_db    | Nombre de la base de datos           |
| `DB_USER`                 | payment_user  | Usuario PostgreSQL                   |
| `DB_PASSWORD`             | payment_pass  | Password PostgreSQL                  |
| `REDIS_HOST`              | localhost     | Host Redis                           |
| `RABBITMQ_HOST`           | localhost     | Host RabbitMQ                        |
| `RESERVATION_TTL_MINUTES` | 15            | TTL de reservas en minutos           |
| `GATEWAY_DELAY_MS`        | 2000          | Delay simulado del gateway (ms)      |
| `GATEWAY_FAILURE_RATE`    | 0.1           | Tasa de fallos del gateway (0.0-1.0) |

---

## 🧪 Tests

```bash
# Tests unitarios (sin Docker requerido)
mvn test

# Tests con cobertura
mvn test jacoco:report
```

---

## 📊 Estados

### OrderStatus
```
PENDING → RESERVED → PAID
   ↓           ↓
CANCELLED   FAILED
   ↑
EXPIRED (scheduler)
```

### PaymentStatus
```
INITIATED → PROCESSING → APPROVED
                ↓
             REJECTED
                ↓
             ERROR
```

---

## 🔧 Patrones Implementados

- ✅ **Arquitectura Hexagonal** (Ports & Adapters)
- ✅ **Rich Domain Model** (business logic en entidades)
- ✅ **CQRS** (lecturas `readOnly=true`, escrituras transaccionales)
- ✅ **Idempotencia** (webhooks via Redis SET NX)
- ✅ **Circuit Breaker + Retry** (Resilience4j en gateway)
- ✅ **Optimistic Locking** (`@Version` en OrderEntity)
- ✅ **Dead Letter Queue** (mensajes fallidos en RabbitMQ)
- ✅ **Virtual Threads** (Java 21, alta concurrencia)
- ✅ **Structured Logging** (MDC + Logstash JSON)
- ✅ **Flyway Migrations** (esquema versionado)
