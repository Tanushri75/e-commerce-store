package com.tanushri.store.orders;

import com.tanushri.store.auth.AuthService;
import com.tanushri.store.users.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock private AuthService authService;
    @Mock private OrderRepository orderRepository;
    @Mock private OrderMapper orderMapper;

    private OrderService service;
    private User currentUser;

    @BeforeEach
    void setUp() {
        service = new OrderService(authService, orderRepository, orderMapper);
        currentUser = new User();
        currentUser.setId(10L);
    }

    @Test
    void shouldGetAllOrdersBelongingToLoggedInUser() {
        var order = new Order();
        var dto = new OrderDto();
        when(authService.getCurrentUser()).thenReturn(currentUser);
        when(orderRepository.getOrdersByCustomer(currentUser)).thenReturn(List.of(order));
        when(orderMapper.toDto(order)).thenReturn(dto);

        var result = service.getAllOrders();

        assertEquals(List.of(dto), result);
        verify(orderRepository).getOrdersByCustomer(currentUser);
        verify(orderMapper).toDto(order);
    }

    @Test
    void shouldReturnEmptyListWhenLoggedInUserHasNoOrders() {
        when(authService.getCurrentUser()).thenReturn(currentUser);
        when(orderRepository.getOrdersByCustomer(currentUser)).thenReturn(List.of());

        assertTrue(service.getAllOrders().isEmpty());

        verify(orderMapper, never()).toDto(any());
    }

    @Test
    void shouldGetOwnedOrderWhenOrderExists() {
        var order = ownedOrder(currentUser, PaymentStatus.PENDING);
        var dto = new OrderDto();
        when(orderRepository.getOrderWithItems(1L)).thenReturn(Optional.of(order));
        when(authService.getCurrentUser()).thenReturn(currentUser);
        when(orderMapper.toDto(order)).thenReturn(dto);

        assertSame(dto, service.getOrder(1L));

        verify(orderRepository).getOrderWithItems(1L);
    }

    @Test
    void shouldThrowNotFoundWhenGetOrderDoesNotExist() {
        when(orderRepository.getOrderWithItems(1L)).thenReturn(Optional.empty());

        assertThrows(OrderNotFoundException.class, () -> service.getOrder(1L));

        verify(authService, never()).getCurrentUser();
    }

    @Test
    void shouldThrowNotFoundWhenGetOrderBelongsToAnotherUser() {
        var otherUser = new User();
        otherUser.setId(20L);
        var order = ownedOrder(otherUser, PaymentStatus.PENDING);
        when(orderRepository.getOrderWithItems(1L)).thenReturn(Optional.of(order));
        when(authService.getCurrentUser()).thenReturn(currentUser);

        assertThrows(OrderNotFoundException.class, () -> service.getOrder(1L));

        verify(orderMapper, never()).toDto(any());
    }

    @Test
    void shouldCancelPendingOrderAndPerformTransition() {
        var order = ownedOrder(currentUser, PaymentStatus.PENDING);
        when(authService.getCurrentUser()).thenReturn(currentUser);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(orderRepository.transition(1L,
                List.of(PaymentStatus.PENDING, PaymentStatus.FAILED),
                PaymentStatus.CANCELLED)).thenReturn(1);

        service.cancelOrder(1L);

        verify(orderRepository).transition(1L,
                List.of(PaymentStatus.PENDING, PaymentStatus.FAILED),
                PaymentStatus.CANCELLED);
    }

    @Test
    void shouldThrowNotFoundWhenCancellingMissingOrder() {
        when(authService.getCurrentUser()).thenReturn(currentUser);
        when(orderRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(OrderNotFoundException.class, () -> service.cancelOrder(1L));

        verify(orderRepository, never()).transition(anyLong(), anyList(), any(PaymentStatus.class));
    }

    @Test
    void shouldThrowNotFoundWhenCancellingOrderBelongsToAnotherUser() {
        var otherUser = new User();
        otherUser.setId(20L);
        var order = ownedOrder(otherUser, PaymentStatus.PENDING);
        when(authService.getCurrentUser()).thenReturn(currentUser);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        assertThrows(OrderNotFoundException.class, () -> service.cancelOrder(1L));

        verify(orderRepository, never()).transition(anyLong(), anyList(), any(PaymentStatus.class));
    }

    @Test
    void shouldThrowNotCancellableWhenPaidOrderCannotTransition() {
        var order = ownedOrder(currentUser, PaymentStatus.PAID);
        when(authService.getCurrentUser()).thenReturn(currentUser);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(orderRepository.transition(1L,
                List.of(PaymentStatus.PENDING, PaymentStatus.FAILED),
                PaymentStatus.CANCELLED)).thenReturn(0);

        var exception = assertThrows(OrderNotCancellableException.class, () -> service.cancelOrder(1L));

        assertEquals("Order cannot be cancelled in status PAID", exception.getMessage());
    }

    @Test
    void shouldPropagateRepositoryFailureWhenGettingAllOrders() {
        when(authService.getCurrentUser()).thenReturn(currentUser);
        when(orderRepository.getOrdersByCustomer(currentUser)).thenThrow(new RuntimeException("database unavailable"));

        assertThrows(RuntimeException.class, () -> service.getAllOrders());
    }

    private static Order ownedOrder(User customer, PaymentStatus status) {
        var order = new Order();
        order.setId(1L);
        order.setCustomer(customer);
        order.setStatus(status);
        return order;
    }
}


