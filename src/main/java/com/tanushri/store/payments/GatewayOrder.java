package com.tanushri.store.payments;

public record GatewayOrder(String id, long amountInMinorUnits, String currency, String publicKey) {
}
