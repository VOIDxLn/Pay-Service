package com.ecommerce.payments.application.mapper;

import com.ecommerce.payments.application.dto.response.PaymentResponse;
import com.ecommerce.payments.domain.model.Payment;
import org.mapstruct.Mapper;

/**
 * MapStruct mapper for Payment domain model ↔ DTO conversion.
 */
@Mapper(componentModel = "spring")
public interface PaymentMapper {

    PaymentResponse toResponse(Payment payment);
}
