package com.tanushri.store.payments;

import java.math.BigDecimal;
import java.util.Optional;

public interface PaymentGateway {
    GatewayOrder createOrder(BigDecimal amount, String currency, String receipt);
    Optional<PaymentResult> parseWebhook(WebhookRequest request);
}
