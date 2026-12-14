package com.tanushri.store.carts;

import com.tanushri.store.products.Product;
import com.tanushri.store.products.ProductNotFoundException;
import com.tanushri.store.products.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock private CartRepository cartRepository;
    @Mock private CartMapper cartMapper;
    @Mock private ProductRepository productRepository;

    private CartService service;
    private UUID cartId;

    @BeforeEach
    void setUp() {
        service = new CartService(cartRepository, cartMapper, productRepository);
        cartId = UUID.fromString("11111111-1111-1111-1111-111111111111");
    }

    @Test
    void shouldCreateCartAndSaveIt() {
        var cart = new Cart();
        var dto = new CartDto();
        dto.setId(cartId);
        when(cartMapper.toDto(any(Cart.class))).thenReturn(dto);

        assertSame(dto, service.createCart());

        verify(cartRepository).save(any(Cart.class));
    }

    @Test
    void shouldAddProductToCartAndSaveCart() {
        var cart = new Cart();
        var product = new Product();
        product.setId(7L);
        var itemDto = new CartItemDto();
        when(cartRepository.findById(cartId)).thenReturn(Optional.of(cart));
        when(productRepository.findById(7L)).thenReturn(Optional.of(product));
        when(cartMapper.toDto(any(CartItem.class))).thenReturn(itemDto);

        assertSame(itemDto, service.addToCart(cartId, 7L));

        assertEquals(1, cart.getCartItems().size());
        verify(cartRepository).save(cart);
    }

    @Test
    void shouldIncrementExistingProductQuantityWhenAddingItAgain() {
        var cart = new Cart();
        var product = new Product();
        product.setId(7L);
        var first = cart.addItem(product);
        first.setQuantity(1);
        when(cartRepository.findById(cartId)).thenReturn(Optional.of(cart));
        when(productRepository.findById(7L)).thenReturn(Optional.of(product));

        service.addToCart(cartId, 7L);

        assertEquals(2, first.getQuantity());
        verify(cartRepository).save(cart);
    }

    @Test
    void shouldThrowCartNotFoundWhenAddingToMissingCart() {
        when(cartRepository.findById(cartId)).thenReturn(Optional.empty());

        assertThrows(CartNotFoundException.class, () -> service.addToCart(cartId, 7L));

        verify(productRepository, never()).findById(any());
        verify(cartRepository, never()).save(any());
    }

    @Test
    void shouldThrowProductNotFoundWhenAddingMissingProduct() {
        when(cartRepository.findById(cartId)).thenReturn(Optional.of(new Cart()));
        when(productRepository.findById(7L)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () -> service.addToCart(cartId, 7L));

        verify(cartRepository, never()).save(any());
    }

    @Test
    void shouldGetCartWhenCartExists() {
        var cart = new Cart();
        var dto = new CartDto();
        dto.setId(cartId);
        when(cartRepository.findById(cartId)).thenReturn(Optional.of(cart));
        when(cartMapper.toDto(cart)).thenReturn(dto);

        assertSame(dto, service.getCart(cartId));

        verify(cartRepository).findById(cartId);
        verify(cartMapper).toDto(cart);
    }

    @Test
    void shouldThrowCartNotFoundWhenGettingMissingCart() {
        when(cartRepository.findById(cartId)).thenReturn(Optional.empty());

        assertThrows(CartNotFoundException.class, () -> service.getCart(cartId));
    }

    @Test
    void shouldUpdateCartItemQuantityAndSaveCart() {
        var cart = new Cart();
        var product = new Product();
        product.setId(7L);
        var item = cart.addItem(product);
        var dto = new CartItemDto();
        when(cartRepository.findById(cartId)).thenReturn(Optional.of(cart));
        when(cartMapper.toDto(item)).thenReturn(dto);

        assertSame(dto, service.updateCartItem(cartId, 7L, 100));

        assertEquals(100, item.getQuantity());
        verify(cartRepository).save(cart);
    }

    @Test
    void shouldThrowProductNotFoundWhenUpdatingMissingCartItem() {
        var cart = new Cart();
        when(cartRepository.findById(cartId)).thenReturn(Optional.of(cart));

        assertThrows(ProductNotFoundException.class, () -> service.updateCartItem(cartId, 7L, 2));

        verify(cartRepository, never()).save(any());
    }

    @Test
    void shouldThrowCartNotFoundWhenUpdatingMissingCart() {
        when(cartRepository.findById(cartId)).thenReturn(Optional.empty());

        assertThrows(CartNotFoundException.class, () -> service.updateCartItem(cartId, 7L, 2));

        verify(cartRepository, never()).save(any());
    }

    @Test
    void shouldRemoveCartItemAndSaveCart() {
        var cart = new Cart();
        var product = new Product();
        product.setId(7L);
        cart.addItem(product);
        when(cartRepository.findById(cartId)).thenReturn(Optional.of(cart));

        service.removeItem(cartId, 7L);

        assertTrue(cart.getCartItems().isEmpty());
        verify(cartRepository).save(cart);
    }

    @Test
    void shouldThrowCartNotFoundWhenRemovingFromMissingCart() {
        when(cartRepository.findById(cartId)).thenReturn(Optional.empty());

        assertThrows(CartNotFoundException.class, () -> service.removeItem(cartId, 7L));

        verify(cartRepository, never()).save(any());
    }

    @Test
    void shouldClearCartAndSaveCart() {
        var cart = new Cart();
        var product = new Product();
        product.setId(7L);
        cart.addItem(product);
        when(cartRepository.findById(cartId)).thenReturn(Optional.of(cart));

        service.clearCart(cartId);

        assertTrue(cart.isEmpty());
        verify(cartRepository).save(cart);
    }

    @Test
    void shouldThrowCartNotFoundWhenClearingMissingCart() {
        when(cartRepository.findById(cartId)).thenReturn(Optional.empty());

        assertThrows(CartNotFoundException.class, () -> service.clearCart(cartId));

        verify(cartRepository, never()).save(any());
    }

    @Test
    void shouldPropagateRepositoryFailureWhenCreatingCart() {
        doThrow(new RuntimeException("database unavailable")).when(cartRepository).save(any(Cart.class));

        assertThrows(RuntimeException.class, () -> service.createCart());
    }
}
