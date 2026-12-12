package com.tanushri.store.payments;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.TreeMap;

@AllArgsConstructor
@RestController
@RequestMapping("/checkout")
public class CheckoutController {

    private final CheckoutService checkoutService;
    private final PaymentWebhookService webhookService;

    @PostMapping
    public CheckoutResponse checkout(@Valid @RequestBody CheckoutRequest request){
        return checkoutService.checkout(request);
    }

    @PostMapping("/webhook")
    public ResponseEntity<Void> webhook(
            @RequestHeader Map<String, String> headers,
            @RequestBody String payload) {
        var headerMap = new TreeMap<String, String>(String.CASE_INSENSITIVE_ORDER);
        headerMap.putAll(headers);
        webhookService.handle(new WebhookRequest(payload, headerMap));
        return ResponseEntity.ok().build();
    }

    @ExceptionHandler(PaymentException.class)
    public ResponseEntity<Map<String, String>> handlePaymentException(PaymentException e) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(InvalidWebhookException.class)
    public ResponseEntity<Map<String, String>> handleInvalidWebhookException() {
        return ResponseEntity.badRequest().body(Map.of("error", "Webhook exception"));
    }
}
