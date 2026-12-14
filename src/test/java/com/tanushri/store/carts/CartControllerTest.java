package com.tanushri.store.carts;

import com.tanushri.store.common.GlobalExceptionHandler;
import com.tanushri.store.products.ProductNotFoundException;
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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class CartControllerTest {

    @Mock private CartService cartService;
    private MockMvc mockMvc;

    private final UUID cartId = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new CartController(cartService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldCreateCartAndReturnCreatedWhenCartIsCreated() throws Exception {
        var dto = new CartDto();
        dto.setId(cartId);
        dto.setItems(List.of());
        dto.setTotalPrice(BigDecimal.ZERO);
        when(cartService.createCart()).thenReturn(dto);

        mockMvc.perform(post("/carts"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/carts/" + cartId))
                .andExpect(jsonPath("$.id").value(cartId.toString()));

        verify(cartService).createCart();
    }

    @Test
    void shouldPropagateServiceFailureWhenCreatingCart() {
        when(cartService.createCart()).thenThrow(new RuntimeException("database unavailable"));

        var exception = assertThrows(jakarta.servlet.ServletException.class,
                () -> mockMvc.perform(post("/carts")));

        assertInstanceOf(RuntimeException.class, exception.getCause());
        verify(cartService).createCart();
    }

    @Test
    void shouldAddItemAndReturnCreatedWhenCartAndProductExist() throws Exception {
        var dto = new CartItemDto();
        dto.setQuantity(1);
        dto.setTotalPrice(BigDecimal.valueOf(99));
        when(cartService.addToCart(cartId, 7L)).thenReturn(dto);

        mockMvc.perform(post("/carts/{cartId}/items", cartId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":7}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quantity").value(1));

        verify(cartService).addToCart(cartId, 7L);
    }

    @Test
    void shouldRejectAddItemWhenProductIdIsMissing() throws Exception {
        mockMvc.perform(post("/carts/{cartId}/items", cartId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(cartService);
    }

    @Test
    void shouldRejectAddItemWhenJsonIsMalformed() throws Exception {
        mockMvc.perform(post("/carts/{cartId}/items", cartId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid Request Body"));

        verifyNoInteractions(cartService);
    }

    @Test
    void shouldReturnNotFoundWhenAddingItemToMissingCart() throws Exception {
        doThrow(new CartNotFoundException()).when(cartService).addToCart(cartId, 7L);

        mockMvc.perform(post("/carts/{cartId}/items", cartId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":7}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Cart not found"));

        verify(cartService).addToCart(cartId, 7L);
    }

    @Test
    void shouldReturnBadRequestWhenAddingMissingProduct() throws Exception {
        doThrow(new ProductNotFoundException()).when(cartService).addToCart(cartId, 7L);

        mockMvc.perform(post("/carts/{cartId}/items", cartId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":7}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Product not found in the cart"));

        verify(cartService).addToCart(cartId, 7L);
    }

    @Test
    void shouldGetCartWhenCartExists() throws Exception {
        var dto = new CartDto();
        dto.setId(cartId);
        dto.setItems(List.of());
        dto.setTotalPrice(BigDecimal.ZERO);
        when(cartService.getCart(cartId)).thenReturn(dto);

        mockMvc.perform(get("/carts/{cartId}", cartId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(cartId.toString()))
                .andExpect(jsonPath("$.items.size()").value(0));

        verify(cartService).getCart(cartId);
    }

    @Test
    void shouldReturnNotFoundWhenGettingMissingCart() throws Exception {
        doThrow(new CartNotFoundException()).when(cartService).getCart(cartId);

        mockMvc.perform(get("/carts/{cartId}", cartId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Cart not found"));

        verify(cartService).getCart(cartId);
    }

    @Test
    void shouldRejectMalformedCartUuidWhenGettingCart() throws Exception {
        mockMvc.perform(get("/carts/not-a-uuid"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(cartService);
    }

    @Test
    void shouldUpdateCartItemAndReturnOkWhenQuantityIsValid() throws Exception {
        var dto = new CartItemDto();
        dto.setQuantity(100);
        dto.setTotalPrice(BigDecimal.valueOf(9900));
        when(cartService.updateCartItem(cartId, 7L, 100)).thenReturn(dto);

        mockMvc.perform(put("/carts/{cartId}/items/{productId}", cartId, 7L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":100}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(100));

        verify(cartService).updateCartItem(cartId, 7L, 100);
    }

    @Test
    void shouldRejectUpdateWhenQuantityIsNull() throws Exception {
        mockMvc.perform(put("/carts/{cartId}/items/{productId}", cartId, 7L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":null}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(cartService);
    }

    @Test
    void shouldRejectUpdateWhenQuantityIsBelowMinimum() throws Exception {
        mockMvc.perform(put("/carts/{cartId}/items/{productId}", cartId, 7L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":0}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(cartService);
    }

    @Test
    void shouldRejectUpdateWhenQuantityIsAboveMaximum() throws Exception {
        mockMvc.perform(put("/carts/{cartId}/items/{productId}", cartId, 7L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":101}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(cartService);
    }

    @Test
    void shouldReturnNotFoundWhenUpdatingItemInMissingCart() throws Exception {
        doThrow(new CartNotFoundException()).when(cartService).updateCartItem(cartId, 7L, 2);

        mockMvc.perform(put("/carts/{cartId}/items/{productId}", cartId, 7L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":2}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Cart not found"));

        verify(cartService).updateCartItem(cartId, 7L, 2);
    }

    @Test
    void shouldReturnBadRequestWhenUpdatingMissingCartItem() throws Exception {
        doThrow(new ProductNotFoundException()).when(cartService).updateCartItem(cartId, 7L, 2);

        mockMvc.perform(put("/carts/{cartId}/items/{productId}", cartId, 7L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":2}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Product not found in the cart"));

        verify(cartService).updateCartItem(cartId, 7L, 2);
    }

    @Test
    void shouldRemoveCartItemAndReturnNoContentWhenSuccessful() throws Exception {
        mockMvc.perform(delete("/carts/{cartId}/items/{productId}", cartId, 7L))
                .andExpect(status().isNoContent());

        verify(cartService).removeItem(cartId, 7L);
    }

    @Test
    void shouldReturnNotFoundWhenRemovingFromMissingCart() throws Exception {
        doThrow(new CartNotFoundException()).when(cartService).removeItem(cartId, 7L);

        mockMvc.perform(delete("/carts/{cartId}/items/{productId}", cartId, 7L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Cart not found"));

        verify(cartService).removeItem(cartId, 7L);
    }

    @Test
    void shouldClearCartAndReturnNoContentWhenSuccessful() throws Exception {
        mockMvc.perform(delete("/carts/{cartId}/items", cartId))
                .andExpect(status().isNoContent());

        verify(cartService).clearCart(cartId);
    }

    @Test
    void shouldReturnNotFoundWhenClearingMissingCart() throws Exception {
        doThrow(new CartNotFoundException()).when(cartService).clearCart(cartId);

        mockMvc.perform(delete("/carts/{cartId}/items", cartId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Cart not found"));

        verify(cartService).clearCart(cartId);
    }
}

