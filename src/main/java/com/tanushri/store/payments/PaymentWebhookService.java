package com.tanushri.store.payments;

import com.tanushri.store.orders.OrderRepository;
import com.tanushri.store.orders.OrderStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;


@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentWebhookService {
    private final PaymentGateway paymentGateway;
    private final OrderRepository orderRepository;

    @Transactional
    public void handle(WebhookRequest request) {
        paymentGateway.parseWebhook(request).ifPresent(result -> {
            var allowedFrom = result.status() == OrderStatus.PAID
                    ? List.of(OrderStatus.PENDING, OrderStatus.FAILED)   // a retry can succeed after a failure
                    : List.of(OrderStatus.PENDING);

            int updated = orderRepository.updateStatus(
                    result.gatewayOrderId(), result.status(), allowedFrom);

            if (updated == 0) {
                log.warn("Webhook {} for payment order {} not applied", result.status(), result.gatewayOrderId());
            }
        });
    }
}
