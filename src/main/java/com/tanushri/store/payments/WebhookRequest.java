package com.tanushri.store.payments;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Map;

@Getter
@AllArgsConstructor
public class WebhookRequest {
    private final String payload;
    private final Map<String, String> headers;
}
