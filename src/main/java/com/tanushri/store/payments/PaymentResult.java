package com.tanushri.store.payments;

import com.tanushri.store.orders.PaymentStatus;

public record PaymentResult(String gatewayOrderId, String gatewayPaymentId, PaymentStatus status) {
}
