package com.tanushri.store.payments;

import com.tanushri.store.auth.AuthService;
import com.tanushri.store.carts.Cart;
import com.tanushri.store.carts.CartEmptyException;
import com.tanushri.store.carts.CartNotFoundException;
import com.tanushri.store.carts.CartRepository;
import com.tanushri.store.carts.CartService;
import com.tanushri.store.orders.Order;
import com.tanushri.store.orders.OrderRepository;
import com.tanushri.store.orders.PaymentStatus;
import com.tanushri.store.products.Product;
import com.tanushri.store.users.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import java.util.function.Consumer;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CheckoutServiceTest {

    @Mock private CartRepository cartRepository;
    @Mock private OrderRepository orderRepository;
    @Mock private AuthService authService;
    @Mock private CartService cartService;
    @Mock private PaymentGateway paymentGateway;
    @Mock private TransactionTemplate tx;

    private CheckoutService service;
    private UUID cartId;

    @BeforeEach
    void setUp() {
        service = new CheckoutService(cartRepository, orderRepository, authService, cartService, paymentGateway, tx);
        cartId = UUID.fromString("11111111-1111-1111-1111-111111111111");
    }

    @Test
    void shouldCheckoutAndClearCartWhenPaymentGatewaySucceeds() {
        var cart = cartWithItem();
        var user = new User();
        user.setId(10L);
        var savedOrder = new Order();
        savedOrder.setId(42L);
        savedOrder.setStatus(PaymentStatus.PENDING);
        savedOrder.setTotalPrice(BigDecimal.valueOf(99));
        var gatewayOrder = new GatewayOrder("gateway-42", 9900L, "INR", "public-key");

        when(cartRepository.getCartWithItems(cartId)).thenReturn(Optional.of(cart));
        when(authService.getCurrentUser()).thenReturn(user);
        doAnswer(invocation -> {
            @SuppressWarnings("unchecked")
            TransactionCallback<Order> callback = invocation.getArgument(0);
            return callback.doInTransaction(mock(TransactionStatus.class));
        }).when(tx).execute(any(TransactionCallback.class));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            var order = invocation.<Order>getArgument(0);
            order.setId(42L);
            return order;
        });
        when(paymentGateway.createOrder(BigDecimal.valueOf(99), "INR", "order_42")).thenReturn(gatewayOrder);
        when(orderRepository.findById(42L)).thenReturn(Optional.of(savedOrder));
        doAnswer(invocation -> {
            Consumer<TransactionStatus> callback = invocation.getArgument(0);
            callback.accept(mock(TransactionStatus.class));
            return null;
        }).when(tx).executeWithoutResult(any(Consumer.class));

        var response = service.checkout(checkoutRequest(cartId));

        assertEquals(42L, response.getOrderId());
        assertEquals("gateway-42", response.getGatewayOrderId());
        assertEquals(9900L, response.getAmount());
        verify(paymentGateway).createOrder(BigDecimal.valueOf(99), "INR", "order_42");
        verify(cartService).clearCart(cartId);
        assertEquals("gateway-42", savedOrder.getGatewayOrderId());
    }

    @Test
    void shouldThrowCartNotFoundWhenCheckoutCartDoesNotExist() {
        when(cartRepository.getCartWithItems(cartId)).thenReturn(Optional.empty());

        assertThrows(CartNotFoundException.class, () -> service.checkout(checkoutRequest(cartId)));

        verifyNoInteractions(authService, paymentGateway, orderRepository);
    }

    @Test
    void shouldThrowCartEmptyWhenCheckoutCartHasNoItems() {
        var cart = new Cart();
        cart.setId(cartId);
        when(cartRepository.getCartWithItems(cartId)).thenReturn(Optional.of(cart));

        assertThrows(CartEmptyException.class, () -> service.checkout(checkoutRequest(cartId)));

        verifyNoInteractions(authService, paymentGateway, orderRepository);
    }

    @Test
    void shouldMarkOrderFailedWhenPaymentGatewayThrows() {
        var cart = cartWithItem();
        var user = new User();
        user.setId(10L);
        var order = new Order();
        order.setId(42L);
        order.setStatus(PaymentStatus.PENDING);
        order.setTotalPrice(BigDecimal.valueOf(99));

        when(cartRepository.getCartWithItems(cartId)).thenReturn(Optional.of(cart));
        when(authService.getCurrentUser()).thenReturn(user);
        doAnswer(invocation -> {
            @SuppressWarnings("unchecked")
            TransactionCallback<Order> callback = invocation.getArgument(0);
            return callback.doInTransaction(mock(TransactionStatus.class));
        }).when(tx).execute(any(TransactionCallback.class));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            var saved = invocation.<Order>getArgument(0);
            saved.setId(42L);
            return saved;
        });
        when(paymentGateway.createOrder(any(), eq("INR"), eq("order_42")))
                .thenThrow(new PaymentException("Gateway timeout", new RuntimeException("timeout")));
        doAnswer(invocation -> {
            Consumer<TransactionStatus> callback = invocation.getArgument(0);
            callback.accept(mock(TransactionStatus.class));
            return null;
        }).when(tx).executeWithoutResult(any(Consumer.class));
        when(orderRepository.findById(42L)).thenReturn(Optional.of(order));

        assertThrows(PaymentException.class, () -> service.checkout(checkoutRequest(cartId)));

        assertEquals(PaymentStatus.FAILED, order.getStatus());
        verify(cartService, never()).clearCart(any());
    }

    @Test
    void shouldPropagateRepositoryFailureWhenLoadingCart() {
        when(cartRepository.getCartWithItems(cartId)).thenThrow(new RuntimeException("database unavailable"));

        assertThrows(RuntimeException.class, () -> service.checkout(checkoutRequest(cartId)));
    }

    private Cart cartWithItem() {
        var cart = new Cart();
        cart.setId(cartId);
        var product = new Product();
        product.setId(7L);
        product.setPrice(BigDecimal.valueOf(99));
        cart.addItem(product);
        return cart;
    }

    private static CheckoutRequest checkoutRequest(UUID cartId) {
        var request = new CheckoutRequest();
        request.setCartId(cartId);
        return request;
    }
}



