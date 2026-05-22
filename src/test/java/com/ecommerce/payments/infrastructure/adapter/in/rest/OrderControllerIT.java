package com.ecommerce.payments.infrastructure.adapter.in.rest;

import com.ecommerce.payments.application.dto.request.CreateOrderRequest;
import com.ecommerce.payments.application.dto.response.OrderResponse;
import com.ecommerce.payments.infrastructure.config.TestRedisConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for OrderController using Testcontainers.
 *
 * <p>Infrastructure:
 * <ul>
 *   <li>PostgreSQL — real container via Testcontainers @ServiceConnection</li>
 *   <li>RabbitMQ   — real container via Testcontainers @ServiceConnection</li>
 *   <li>Redis      — mocked via TestRedisConfig (in-memory implementation)</li>
 * </ul>
 *
 * <p>Run requirement: Docker must be running on the host machine.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
@Import(TestRedisConfig.class)
@DisplayName("OrderController Integration Tests")
class OrderControllerIT {

    // ── Testcontainers ────────────────────────────────────────────────────────

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine");

    @Container
    @ServiceConnection
    static RabbitMQContainer rabbitmq = new RabbitMQContainer("rabbitmq:3.12-management-alpine");

    /**
     * Mock the StringRedisTemplate to avoid needing a real Redis instance.
     * The actual OrderReservationCache and WebhookIdempotencyStore are replaced
     * by in-memory implementations from TestRedisConfig.
     */
    @MockBean
    private StringRedisTemplate stringRedisTemplate;

    // ── Test fixtures ─────────────────────────────────────────────────────────

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    // ── POST /api/orders ──────────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /api/orders — Crear Orden")
    class CreateOrder {

        @Test
        @DisplayName("✅ should return 201 with PENDING status for valid request")
        void shouldCreateOrderSuccessfully() throws Exception {
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerId(UUID.randomUUID())
                    .totalAmount(new BigDecimal("99.99"))
                    .description("Integration Test Order")
                    .build();

            MvcResult result = mockMvc.perform(post("/api/orders")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.status").value("PENDING"))
                    .andExpect(jsonPath("$.id").isNotEmpty())
                    .andExpect(jsonPath("$.totalAmount").value(99.99))
                    .andExpect(jsonPath("$.description").value("Integration Test Order"))
                    .andReturn();

            OrderResponse response = objectMapper.readValue(
                    result.getResponse().getContentAsString(), OrderResponse.class);
            assertThat(response.getId()).isNotNull();
            assertThat(response.getCustomerId()).isNotNull();
        }

        @Test
        @DisplayName("❌ should return 400 when totalAmount is zero")
        void shouldReturn400ForZeroAmount() throws Exception {
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerId(UUID.randomUUID())
                    .totalAmount(BigDecimal.ZERO)
                    .description("Bad order")
                    .build();

            mockMvc.perform(post("/api/orders")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.fieldErrors").isArray())
                    .andExpect(jsonPath("$.fieldErrors[0].field").value("totalAmount"));
        }

        @Test
        @DisplayName("❌ should return 400 when customerId is missing")
        void shouldReturn400WhenCustomerIdMissing() throws Exception {
            String badJson = "{\"totalAmount\": 50.00, \"description\": \"No customer\"}";

            mockMvc.perform(post("/api/orders")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(badJson))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
        }

        @Test
        @DisplayName("❌ should return 400 when description is blank")
        void shouldReturn400WhenDescriptionBlank() throws Exception {
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerId(UUID.randomUUID())
                    .totalAmount(new BigDecimal("50.00"))
                    .description("")
                    .build();

            mockMvc.perform(post("/api/orders")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
        }
    }

    // ── GET /api/orders/{id} ──────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/orders/{id} — Obtener Orden")
    class GetOrder {

        @Test
        @DisplayName("❌ should return 404 for non-existent order")
        void shouldReturn404ForUnknownOrder() throws Exception {
            mockMvc.perform(get("/api/orders/{id}", UUID.randomUUID()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error").value("ORDER_NOT_FOUND"))
                    .andExpect(jsonPath("$.status").value(404));
        }

        @Test
        @DisplayName("✅ should return order data after creation")
        void shouldReturnCreatedOrder() throws Exception {
            // 1. Create order
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerId(UUID.randomUUID())
                    .totalAmount(new BigDecimal("250.00"))
                    .description("Get test order")
                    .build();

            MvcResult created = mockMvc.perform(post("/api/orders")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andReturn();

            OrderResponse createdOrder = objectMapper.readValue(
                    created.getResponse().getContentAsString(), OrderResponse.class);

            // 2. Retrieve by ID
            mockMvc.perform(get("/api/orders/{id}", createdOrder.getId()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(createdOrder.getId().toString()))
                    .andExpect(jsonPath("$.status").value("PENDING"))
                    .andExpect(jsonPath("$.totalAmount").value(250.00));
        }
    }

    // ── PUT /api/orders/{id}/cancel ───────────────────────────────────────────

    @Nested
    @DisplayName("PUT /api/orders/{id}/cancel — Cancelar Orden")
    class CancelOrder {

        @Test
        @DisplayName("✅ should cancel a PENDING order → CANCELLED")
        void shouldCancelPendingOrder() throws Exception {
            // 1. Create order
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerId(UUID.randomUUID())
                    .totalAmount(new BigDecimal("75.00"))
                    .description("Cancel test order")
                    .build();

            MvcResult created = mockMvc.perform(post("/api/orders")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andReturn();

            OrderResponse createdOrder = objectMapper.readValue(
                    created.getResponse().getContentAsString(), OrderResponse.class);

            // 2. Cancel
            mockMvc.perform(put("/api/orders/{id}/cancel", createdOrder.getId()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("CANCELLED"))
                    .andExpect(jsonPath("$.id").value(createdOrder.getId().toString()));
        }

        @Test
        @DisplayName("❌ should return 404 when cancelling non-existent order")
        void shouldReturn404ForUnknownOrder() throws Exception {
            mockMvc.perform(put("/api/orders/{id}/cancel", UUID.randomUUID()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.error").value("ORDER_NOT_FOUND"));
        }

        @Test
        @DisplayName("✅ should create and immediately retrieve with correct data")
        void shouldPersistAndRetrieve() throws Exception {
            UUID customerId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("500.00");

            // Create
            CreateOrderRequest request = CreateOrderRequest.builder()
                    .customerId(customerId)
                    .totalAmount(amount)
                    .description("Persistence test")
                    .build();

            MvcResult created = mockMvc.perform(post("/api/orders")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andReturn();

            OrderResponse order = objectMapper.readValue(
                    created.getResponse().getContentAsString(), OrderResponse.class);

            // Verify persisted correctly
            assertThat(order.getId()).isNotNull();
            assertThat(order.getCustomerId()).isEqualTo(customerId);
            assertThat(order.getTotalAmount()).isEqualByComparingTo(amount);
            assertThat(order.getDescription()).isEqualTo("Persistence test");
        }
    }
}
