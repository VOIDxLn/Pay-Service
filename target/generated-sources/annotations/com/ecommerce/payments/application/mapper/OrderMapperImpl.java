package com.ecommerce.payments.application.mapper;

import com.ecommerce.payments.application.dto.response.OrderResponse;
import com.ecommerce.payments.domain.model.Order;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-05-18T02:42:18-0500",
    comments = "version: 1.5.5.Final, compiler: Eclipse JDT (IDE) 3.46.0.v20260407-0427, environment: Java 21.0.10 (Eclipse Adoptium)"
)
@Component
public class OrderMapperImpl implements OrderMapper {

    @Override
    public OrderResponse toResponse(Order order) {
        if ( order == null ) {
            return null;
        }

        OrderResponse.OrderResponseBuilder orderResponse = OrderResponse.builder();

        orderResponse.createdAt( order.getCreatedAt() );
        orderResponse.customerId( order.getCustomerId() );
        orderResponse.description( order.getDescription() );
        orderResponse.id( order.getId() );
        orderResponse.reservationExpiration( order.getReservationExpiration() );
        orderResponse.status( order.getStatus() );
        orderResponse.totalAmount( order.getTotalAmount() );
        orderResponse.updatedAt( order.getUpdatedAt() );

        return orderResponse.build();
    }
}
