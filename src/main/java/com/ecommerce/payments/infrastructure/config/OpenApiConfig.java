package com.ecommerce.payments.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Value("${server.port:8080}")
    private String serverPort;

    @Bean
    public OpenAPI paymentServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Payment Service API")
                        .description("""
                                Microservicio de pagos asíncronos con arquitectura hexagonal.
                                
                                **Flujo principal:**
                                1. `POST /api/orders` — Crear una orden (estado: PENDING)
                                2. `POST /api/payments` — Iniciar pago asíncrono (estado: INITIATED → RESERVED)
                                3. El sistema procesa el pago vía RabbitMQ + Gateway Sandbox
                                4. `POST /api/payments/webhook` — Gateway notifica el resultado
                                5. `GET /api/orders/{id}` — Consultar estado final (PAID/FAILED)
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Payment Service Team")
                                .email("payments@ecommerce.com"))
                        .license(new License().name("MIT")))
                .servers(List.of(
                        new Server().url("http://localhost:" + serverPort).description("Local"),
                        new Server().url("http://payment-service:8080").description("Docker")
                ));
    }
}
