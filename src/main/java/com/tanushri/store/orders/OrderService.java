package com.tanushri.store.orders;

import com.tanushri.store.auth.AuthService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@AllArgsConstructor
@Service
public class OrderService {

    private final AuthService authService;
    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;

    public List<OrderDto> getAllOrders(){
        var user = authService.getCurrentUser();
        var orders = orderRepository.getOrdersByCustomer(user);
        return orders.stream().map(orderMapper::toDto).toList();
    }

    public OrderDto getOrder(Long orderId){
        var order = orderRepository.getOrderWithItems(orderId)
                .orElseThrow(OrderNotFoundException::new);
        var user = authService.getCurrentUser();
        if(!order.isPlacedBy(user))
            throw new OrderNotFoundException();
        return orderMapper.toDto(order);
    }

    public void cancelOrder(Long orderId) {
        var user = authService.getCurrentUser();
        var order = orderRepository.findById(orderId).orElseThrow(OrderNotFoundException::new);
        if(!order.isPlacedBy(user)) throw new OrderNotFoundException();

        int updated = orderRepository.transition(
                orderId,
                List.of(PaymentStatus.PENDING, PaymentStatus.FAILED),
                PaymentStatus.CANCELLED);
        if(updated == 0)
            throw new OrderNotCancellableException(order.getStatus());
    }
}