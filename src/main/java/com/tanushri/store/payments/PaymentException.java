package com.tanushri.store.payments;

public class PaymentException extends RuntimeException{
    public PaymentException(String message, Throwable throwable) { super(message, throwable); }
}
