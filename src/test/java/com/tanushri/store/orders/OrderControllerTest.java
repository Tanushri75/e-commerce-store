package com.tanushri.store.orders;

import com.tanushri.store.common.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class OrderControllerTest {

    @Mock private OrderService orderService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new OrderController(orderService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldGetAllOrdersBelongingToLoggedInUser() throws Exception {
        var dto = orderDto();
        when(orderService.getAllOrders()).thenReturn(List.of(dto));

        mockMvc.perform(get("/orders"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].id").value(1L));

        verify(orderService, times(1)).getAllOrders();
    }

    @Test
    void shouldGetEmptyOrderListWhenUserHasNoOrders() throws Exception {
        when(orderService.getAllOrders()).thenReturn(List.of());

        mockMvc.perform(get("/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size()").value(0));

        verify(orderService).getAllOrders();
    }

    @Test
    void shouldPropagateServiceFailureWhenGettingAllOrders() {
        when(orderService.getAllOrders()).thenThrow(new RuntimeException("database unavailable"));

        var exception = org.junit.jupiter.api.Assertions.assertThrows(jakarta.servlet.ServletException.class,
                () -> mockMvc.perform(get("/orders")));

        assertInstanceOf(RuntimeException.class, exception.getCause());
    }

    @Test
    void shouldGetAnOrderWhenProvidedValidOrderId() throws Exception {
        var dto = orderDto();
        dto.setItems(List.of());
        when(orderService.getOrder(1L)).thenReturn(dto);

        mockMvc.perform(get("/orders/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.items.size()").value(0))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.totalPrice").value(0));

        verify(orderService).getOrder(1L);
    }

    @Test
    void shouldReturnNotFoundWhenOrderDoesNotExist() throws Exception {
        when(orderService.getOrder(1L)).thenThrow(new OrderNotFoundException());

        mockMvc.perform(get("/orders/1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Order not found"));

        verify(orderService).getOrder(1L);
    }

    @Test
    void shouldCancelOrderAndReturnNoContentWhenCancellationSucceeds() throws Exception {
        mockMvc.perform(post("/orders/1"))
                .andExpect(status().isNoContent());

        verify(orderService).cancelOrder(1L);
    }

    @Test
    void shouldReturnConflictWhenOrderCannotBeCancelled() throws Exception {
        doThrow(new OrderNotCancellableException(PaymentStatus.PAID))
                .when(orderService).cancelOrder(1L);

        mockMvc.perform(post("/orders/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Order cannot be cancelled in status PAID"));

        verify(orderService).cancelOrder(1L);
    }

    @Test
    void shouldReturnNotFoundWhenCancellingMissingOrder() throws Exception {
        doThrow(new OrderNotFoundException()).when(orderService).cancelOrder(1L);

        mockMvc.perform(post("/orders/1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Order not found"));

        verify(orderService).cancelOrder(1L);
    }

    @Test
    void shouldPropagateServiceFailureWhenCancellingOrder() {
        doThrow(new RuntimeException("database unavailable")).when(orderService).cancelOrder(1L);

        var exception = org.junit.jupiter.api.Assertions.assertThrows(jakarta.servlet.ServletException.class,
                () -> mockMvc.perform(post("/orders/1")));

        assertInstanceOf(RuntimeException.class, exception.getCause());
        verify(orderService).cancelOrder(1L);
    }

    private static OrderDto orderDto() {
        var dto = new OrderDto();
        dto.setId(1L);
        dto.setStatus(PaymentStatus.PENDING);
        dto.setItems(List.of());
        dto.setTotalPrice(BigDecimal.ZERO);
        return dto;
    }
}

