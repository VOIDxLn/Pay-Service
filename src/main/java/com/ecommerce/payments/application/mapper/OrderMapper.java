package com.ecommerce.payments.application.mapper;

import com.ecommerce.payments.application.dto.response.OrderResponse;
import com.ecommerce.payments.domain.model.Order;
import org.mapstruct.Mapper;

/**
 * MapStruct mapper for Order domain model ↔ DTO conversion.
 */
@Mapper(componentModel = "spring")
public interface OrderMapper {

    OrderResponse toResponse(Order order);
}
