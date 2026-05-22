package com.ecommerce.payments.application.mapper;

import com.ecommerce.payments.application.dto.response.PaymentResponse;
import com.ecommerce.payments.domain.model.Payment;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-05-18T02:42:18-0500",
    comments = "version: 1.5.5.Final, compiler: Eclipse JDT (IDE) 3.46.0.v20260407-0427, environment: Java 21.0.10 (Eclipse Adoptium)"
)
@Component
public class PaymentMapperImpl implements PaymentMapper {

    @Override
    public PaymentResponse toResponse(Payment payment) {
        if ( payment == null ) {
            return null;
        }

        PaymentResponse.PaymentResponseBuilder paymentResponse = PaymentResponse.builder();

        paymentResponse.createdAt( payment.getCreatedAt() );
        paymentResponse.gatewayResponse( payment.getGatewayResponse() );
        paymentResponse.id( payment.getId() );
        paymentResponse.orderId( payment.getOrderId() );
        paymentResponse.paymentReference( payment.getPaymentReference() );
        paymentResponse.paymentStatus( payment.getPaymentStatus() );
        paymentResponse.updatedAt( payment.getUpdatedAt() );

        return paymentResponse.build();
    }
}
