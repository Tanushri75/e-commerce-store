package com.tanushri.store.payments;

import com.tanushri.store.auth.AuthService;
import com.tanushri.store.carts.CartService;
import com.tanushri.store.orders.Order;
import com.tanushri.store.carts.CartEmptyException;
import com.tanushri.store.carts.CartNotFoundException;
import com.tanushri.store.carts.CartRepository;
import com.tanushri.store.orders.OrderRepository;
import com.tanushri.store.orders.PaymentStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@RequiredArgsConstructor
@Service
public class CheckoutService {

    private final CartRepository cartRepository;
    private final OrderRepository orderRepository;
    private final AuthService authService;
    private final CartService cartService;
    private final PaymentGateway paymentGateway;
    private final TransactionTemplate tx;

    public CheckoutResponse checkout(CheckoutRequest request){
        var cart = cartRepository.getCartWithItems(request.getCartId()).orElse(null);
        if(cart == null)
            throw new CartNotFoundException();
        if(cart.isEmpty())
            throw new CartEmptyException();

        var user = authService.getCurrentUser();

        // tx 1 : save the order as PENDING
        var order = tx.execute(status -> orderRepository.save(Order.fromCart(cart, user)));

        // no tx: call the gateway, with our order id in the receipt
        GatewayOrder gatewayOrder;
        try {
            gatewayOrder = paymentGateway.createOrder(
                    order.getTotalPrice(), "INR", "order_" + order.getId());
        } catch (RuntimeException e) {
            markFailed(order.getId());
            throw e;
        }

        // tx 2 : attach the gateway order id and clear the cart
        tx.executeWithoutResult(status -> {
            var managed = orderRepository.findById(order.getId()).orElseThrow();
            managed.setGatewayOrderId(gatewayOrder.id());
            cartService.clearCart(cart.getId());
        });

        return new CheckoutResponse(
                order.getId(),
                gatewayOrder.id(),
                gatewayOrder.amountInMinorUnits(),
                gatewayOrder.currency(),
                gatewayOrder.publicKey());
    }

    private void markFailed(Long orderId) {
        tx.executeWithoutResult(status ->
                orderRepository.findById(orderId)
                        .ifPresent(o -> o.setStatus(PaymentStatus.FAILED)));
    }
}
