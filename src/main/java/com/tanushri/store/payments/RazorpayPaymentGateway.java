package com.tanushri.store.payments;

import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import com.tanushri.store.orders.PaymentStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.json.JSONObject;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

@RequiredArgsConstructor
@Component
public class RazorpayPaymentGateway implements PaymentGateway{

    private final RazorpayClient client;

    @Value("${razorpay.key-id}")
    private String keyId;
    @Value("${razorpay.webhook-secret}")
    private String webhookSecret;

    @Override
    public GatewayOrder createOrder(BigDecimal amount, String currency, String receipt) {
        try {
            long minor = amount.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact();
            var options = new JSONObject()
                    .put("amount", minor)
                    .put("currency", currency)
                    .put("receipt", receipt);

            var rzpOrder = client.orders.create(options);
            return new GatewayOrder(rzpOrder.get("id"), minor, currency, keyId);
        } catch (RazorpayException exception) {
            throw new PaymentException("Could not create payment order", exception);
        }
    }

    @Override
    public Optional<PaymentResult> parseWebhook(WebhookRequest request) {
        String signature = request.getHeaders().get("X-Razorpay-Signature");
        if(signature == null)
            throw new InvalidWebhookException();
        try {
            if (!Utils.verifyWebhookSignature(request.getPayload(), signature, webhookSecret))
                throw new InvalidWebhookException();
        } catch (RazorpayException e) {
            throw new InvalidWebhookException();
        }

        var json = new JSONObject(request.getPayload());
        PaymentStatus status = switch (json.optString("event")) {
            case "payment.captured" -> PaymentStatus.PAID;
            case "payment.failed"   -> PaymentStatus.FAILED;
            default -> null;
        };
        if (status == null)
            return Optional.empty();

        var entity = json.getJSONObject("payload").getJSONObject("payment").getJSONObject("entity");
        return Optional.of(new PaymentResult(entity.getString("order_id"), entity.getString("id"), status));
    }
}
