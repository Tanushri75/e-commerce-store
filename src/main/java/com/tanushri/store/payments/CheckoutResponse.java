package com.tanushri.store.payments;

import lombok.AllArgsConstructor;
import lombok.Data;

@AllArgsConstructor
@Data
public class CheckoutResponse {
    private Long orderId;
    private String gatewayOrderId;
    private long amount;
    private String currency;
    private String publicKey;
}
