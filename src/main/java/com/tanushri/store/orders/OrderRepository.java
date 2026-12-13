package com.tanushri.store.orders;

import com.tanushri.store.users.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    @EntityGraph(attributePaths = "items.product")
    @Query("SELECT o FROM Order o WHERE o.customer = :customer")
    List<Order> getOrdersByCustomer(@Param("customer") User customer);

    @EntityGraph(attributePaths = "items.product")
    @Query("SELECT o FROM Order o WHERE o.id = :orderId")
    Optional<Order> getOrderWithItems(@Param("orderId") Long orderId);

    @Modifying
    @Query("update Order o set o.status = :newStatus " +
            "where o.gatewayOrderId = :id and o.status in :allowedFrom")
    int updateStatus(@Param("id") String id,
                     @Param("newStatus") PaymentStatus newStatus,
                     @Param("allowedFrom") Collection<PaymentStatus> allowedFrom);

    @Transactional
    @Modifying
    @Query("UPDATE Order o SET o.status = :to WHERE o.id = :id AND o.status IN :from ")
    int transition(@Param("id") Long id,
                   @Param("from") List<PaymentStatus> from,
                   @Param("to") PaymentStatus to);
}
