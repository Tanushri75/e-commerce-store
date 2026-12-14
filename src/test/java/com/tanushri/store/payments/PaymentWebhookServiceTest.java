package com.tanushri.store.payments;

import com.tanushri.store.orders.OrderRepository;
import com.tanushri.store.orders.PaymentStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentWebhookServiceTest {

    @Mock private PaymentGateway paymentGateway;
    @Mock private OrderRepository orderRepository;

    private PaymentWebhookService service;

    @BeforeEach
    void setUp() {
        service = new PaymentWebhookService(paymentGateway, orderRepository);
    }

    @Test
    void shouldUpdateOrderToPaidForPendingOrFailedOrder() {
        var result = new PaymentResult("gateway-42", "payment-42", PaymentStatus.PAID);
        var request = new WebhookRequest("payload", Map.of("X-Signature", "signature"));
        when(paymentGateway.parseWebhook(request)).thenReturn(Optional.of(result));
        when(orderRepository.updateStatus("gateway-42", PaymentStatus.PAID,
                List.of(PaymentStatus.PENDING, PaymentStatus.FAILED))).thenReturn(1);

        service.handle(request);

        verify(orderRepository).updateStatus("gateway-42", PaymentStatus.PAID,
                List.of(PaymentStatus.PENDING, PaymentStatus.FAILED));
    }

    @Test
    void shouldUpdateOrderToFailedOnlyForPendingOrder() {
        var result = new PaymentResult("gateway-42", "payment-42", PaymentStatus.FAILED);
        var request = new WebhookRequest("payload", Map.of());
        when(paymentGateway.parseWebhook(request)).thenReturn(Optional.of(result));
        when(orderRepository.updateStatus("gateway-42", PaymentStatus.FAILED,
                List.of(PaymentStatus.PENDING))).thenReturn(1);

        service.handle(request);

        verify(orderRepository).updateStatus("gateway-42", PaymentStatus.FAILED,
                List.of(PaymentStatus.PENDING));
    }

    @Test
    void shouldIgnoreWebhookWhenGatewayReturnsNoPaymentResult() {
        var request = new WebhookRequest("invalid payload", Map.of());
        when(paymentGateway.parseWebhook(request)).thenReturn(Optional.empty());

        service.handle(request);

        verifyNoInteractions(orderRepository);
    }

    @Test
    void shouldStillCompleteWhenNoOrderMatchesWebhookTransition() {
        var result = new PaymentResult("gateway-42", "payment-42", PaymentStatus.PAID);
        var request = new WebhookRequest("payload", Map.of());
        when(paymentGateway.parseWebhook(request)).thenReturn(Optional.of(result));
        when(orderRepository.updateStatus("gateway-42", PaymentStatus.PAID,
                List.of(PaymentStatus.PENDING, PaymentStatus.FAILED))).thenReturn(0);

        service.handle(request);

        verify(orderRepository).updateStatus("gateway-42", PaymentStatus.PAID,
                List.of(PaymentStatus.PENDING, PaymentStatus.FAILED));
    }
}


