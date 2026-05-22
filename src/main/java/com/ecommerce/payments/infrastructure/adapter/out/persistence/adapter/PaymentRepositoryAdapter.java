package com.ecommerce.payments.infrastructure.adapter.out.persistence.adapter;

import com.ecommerce.payments.domain.model.Payment;
import com.ecommerce.payments.domain.port.out.PaymentRepository;
import com.ecommerce.payments.infrastructure.adapter.out.persistence.entity.PaymentEntity;
import com.ecommerce.payments.infrastructure.adapter.out.persistence.repository.PaymentJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class PaymentRepositoryAdapter implements PaymentRepository {

    private final PaymentJpaRepository jpaRepository;

    @Override
    public Payment save(Payment payment) {
        return toDomain(jpaRepository.save(toEntity(payment)));
    }

    @Override
    public Optional<Payment> findById(UUID paymentId) {
        return jpaRepository.findById(paymentId).map(this::toDomain);
    }

    @Override
    public Optional<Payment> findByPaymentReference(String paymentReference) {
        return jpaRepository.findByPaymentReference(paymentReference).map(this::toDomain);
    }

    // ── Mapping ──────────────────────────────────────────────────────────────

    private PaymentEntity toEntity(Payment p) {
        return PaymentEntity.builder()
                .id(p.getId())
                .orderId(p.getOrderId())
                .paymentReference(p.getPaymentReference())
                .paymentStatus(p.getPaymentStatus())
                .gatewayResponse(p.getGatewayResponse())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .build();
    }

    private Payment toDomain(PaymentEntity e) {
        return Payment.builder()
                .id(e.getId())
                .orderId(e.getOrderId())
                .paymentReference(e.getPaymentReference())
                .paymentStatus(e.getPaymentStatus())
                .gatewayResponse(e.getGatewayResponse())
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .build();
    }
}
