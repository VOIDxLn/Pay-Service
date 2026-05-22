package com.ecommerce.payments.infrastructure.adapter.in.rest;

import com.ecommerce.payments.application.dto.request.CreateOrderRequest;
import com.ecommerce.payments.application.dto.response.ApiErrorResponse;
import com.ecommerce.payments.application.dto.response.OrderResponse;
import com.ecommerce.payments.application.mapper.OrderMapper;
import com.ecommerce.payments.domain.model.Order;
import com.ecommerce.payments.domain.port.in.CancelOrderUseCase;
import com.ecommerce.payments.domain.port.in.CreateOrderUseCase;
import com.ecommerce.payments.domain.port.in.GetOrderUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Tag(name = "Orders", description = "Order management operations")
public class OrderController {

    private final CreateOrderUseCase createOrderUseCase;
    private final GetOrderUseCase getOrderUseCase;
    private final CancelOrderUseCase cancelOrderUseCase;
    private final OrderMapper orderMapper;

    @Operation(summary = "Create a new order", description = "Creates an order in PENDING state.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Order created"),
            @ApiResponse(responseCode = "400", description = "Validation error",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        log.info("POST /api/orders — customerId={}", request.getCustomerId());
        Order order = createOrderUseCase.createOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(orderMapper.toResponse(order));
    }

    @Operation(summary = "Get order by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Order found"),
            @ApiResponse(responseCode = "404", description = "Order not found",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrder(@PathVariable UUID id) {
        log.debug("GET /api/orders/{}", id);
        return ResponseEntity.ok(orderMapper.toResponse(getOrderUseCase.getOrder(id)));
    }

    @Operation(summary = "Cancel an order", description = "Only PENDING or RESERVED orders can be cancelled.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Order cancelled"),
            @ApiResponse(responseCode = "404", description = "Order not found",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Order cannot be cancelled",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    @PutMapping("/{id}/cancel")
    public ResponseEntity<OrderResponse> cancelOrder(@PathVariable UUID id) {
        log.info("PUT /api/orders/{}/cancel", id);
        return ResponseEntity.ok(orderMapper.toResponse(cancelOrderUseCase.cancelOrder(id)));
    }
}
