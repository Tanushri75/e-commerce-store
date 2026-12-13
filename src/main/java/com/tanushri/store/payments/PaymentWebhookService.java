package com.tanushri.store.payments;

import com.tanushri.store.orders.OrderRepository;
import com.tanushri.store.orders.PaymentStatus;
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
            var allowedFrom = result.status() == PaymentStatus.PAID
                    ? List.of(PaymentStatus.PENDING, PaymentStatus.FAILED)   // a retry can succeed after a failure
                    : List.of(PaymentStatus.PENDING);

            int updated = orderRepository.updateStatus(
                    result.gatewayOrderId(), result.status(), allowedFrom);

            if (updated == 0) {
                log.warn("Webhook {} for payment order {} not applied", result.status(), result.gatewayOrderId());
            }
        });
    }
}
