package com.tanushri.store.orders;

public class OrderNotCancellableException extends RuntimeException {
    public OrderNotCancellableException(PaymentStatus status) {
        super("Order cannot be cancelled in status " + status);
    }
}
