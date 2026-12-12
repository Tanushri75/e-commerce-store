package com.tanushri.store.payments;

import com.tanushri.store.orders.OrderStatus;

public record PaymentResult(String gatewayOrderId, String gatewayPaymentId, OrderStatus status) {
}
