package com.ecommerce.payments.infrastructure.adapter.out.persistence.repository;

import com.ecommerce.payments.domain.model.OrderStatus;
import com.ecommerce.payments.infrastructure.adapter.out.persistence.entity.OrderEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface OrderJpaRepository extends JpaRepository<OrderEntity, UUID> {

    @Query("SELECT o FROM OrderEntity o WHERE o.status = :status AND o.reservationExpiration < :now")
    List<OrderEntity> findExpiredReservations(@Param("now") LocalDateTime now,
                                              @Param("status") OrderStatus status);
}
