package com.tanushri.store.payments;

import com.tanushri.store.common.GlobalExceptionHandler;
import com.tanushri.store.carts.CartNotFoundException;
import com.tanushri.store.carts.CartEmptyException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class CheckoutControllerTest {

    @Mock private CheckoutService checkoutService;
    @Mock private PaymentWebhookService webhookService;

    private MockMvc mockMvc;
    private final UUID cartId = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new CheckoutController(checkoutService, webhookService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldCheckoutAndReturnResponseWhenCartIdIsValid() throws Exception {
        var response = new CheckoutResponse(42L, "gateway-42", 9900L, "INR", "public-key");
        when(checkoutService.checkout(argThat(request -> cartId.equals(request.getCartId())))).thenReturn(response);

        mockMvc.perform(post("/checkout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cartId\":\"" + cartId + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(42))
                .andExpect(jsonPath("$.gatewayOrderId").value("gateway-42"))
                .andExpect(jsonPath("$.amount").value(9900))
                .andExpect(jsonPath("$.currency").value("INR"));

        verify(checkoutService).checkout(argThat(request -> cartId.equals(request.getCartId())));
    }

    @Test
    void shouldRejectCheckoutWhenCartIdIsMissing() throws Exception {
        mockMvc.perform(post("/checkout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(checkoutService);
    }

    @Test
    void shouldRejectCheckoutWhenCartIdIsNull() throws Exception {
        mockMvc.perform(post("/checkout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cartId\":null}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(checkoutService);
    }

    @Test
    void shouldRejectCheckoutWhenCartIdIsMalformed() throws Exception {
        mockMvc.perform(post("/checkout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cartId\":\"not-a-uuid\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid Request Body"));

        verifyNoInteractions(checkoutService);
    }

    @Test
    void shouldRejectCheckoutWhenCartDoesNotExist() throws Exception {
        doThrow(new CartNotFoundException()).when(checkoutService).checkout(any(CheckoutRequest.class));

        mockMvc.perform(post("/checkout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cartId\":\"" + cartId + "\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Cart not found"));

        verify(checkoutService).checkout(any(CheckoutRequest.class));
    }

    @Test
    void shouldRejectCheckoutWhenCartIsEmpty() throws Exception {
        doThrow(new CartEmptyException()).when(checkoutService).checkout(any(CheckoutRequest.class));

        mockMvc.perform(post("/checkout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cartId\":\"" + cartId + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Cart is empty"));

        verify(checkoutService).checkout(any(CheckoutRequest.class));
    }

    @Test
    void shouldReturnBadGatewayWhenPaymentGatewayFails() throws Exception {
        doThrow(new PaymentException("Gateway timeout", new RuntimeException("timeout")))
                .when(checkoutService).checkout(any(CheckoutRequest.class));

        mockMvc.perform(post("/checkout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cartId\":\"" + cartId + "\"}"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.error").value("Gateway timeout"));

        verify(checkoutService).checkout(any(CheckoutRequest.class));
    }

    @Test
    void shouldPropagateUnexpectedServiceFailureWhenCheckingOut() {
        doThrow(new RuntimeException("database unavailable"))
                .when(checkoutService).checkout(any(CheckoutRequest.class));

        var exception = assertThrows(jakarta.servlet.ServletException.class,
                () -> mockMvc.perform(post("/checkout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cartId\":\"" + cartId + "\"}")));

        assertInstanceOf(RuntimeException.class, exception.getCause());
    }

    @Test
    void shouldHandleWebhookAndNormalizeHeaderNames() throws Exception {
        mockMvc.perform(post("/checkout/webhook")
                        .header("X-Signature", "signature-value")
                        .header("X-Retry", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"event\":\"paid\"}"))
                .andExpect(status().isOk());

        var captor = ArgumentCaptor.forClass(WebhookRequest.class);
        verify(webhookService).handle(captor.capture());
        var request = captor.getValue();
        assertEquals("{\"event\":\"paid\"}", request.getPayload());
        assertEquals("signature-value", request.getHeaders().get("X-Signature"));
        assertEquals("1", request.getHeaders().get("x-retry"));
    }

    @Test
    void shouldReturnBadRequestWhenWebhookIsInvalid() throws Exception {
        doThrow(new InvalidWebhookException()).when(webhookService).handle(any(WebhookRequest.class));

        mockMvc.perform(post("/checkout/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Signature", "invalid")
                        .content("not-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Webhook exception"));

        verify(webhookService).handle(any(WebhookRequest.class));
    }

    @Test
    void shouldPropagateUnexpectedWebhookServiceFailure() {
        doThrow(new RuntimeException("database unavailable"))
                .when(webhookService).handle(any(WebhookRequest.class));

        var exception = assertThrows(jakarta.servlet.ServletException.class,
                () -> mockMvc.perform(post("/checkout/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("payload")));

        assertInstanceOf(RuntimeException.class, exception.getCause());
    }
}

