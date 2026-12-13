package com.tanushri.store.carts;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@AllArgsConstructor
@RestController
@RequestMapping("/carts")
@Tag(name = "cart")
public class CartController {

    private final CartService cartService;

    @PostMapping
    @Operation(summary = "Creates a cart", description = "This API creates a new cart")
    public ResponseEntity<CartDto> createCart(UriComponentsBuilder builder){
        CartDto cartDto = cartService.createCart();
        URI uri = builder.path("/carts/{id}").buildAndExpand(cartDto.getId()).toUri();
        return ResponseEntity.created(uri).body(cartDto);
    }

    @Operation(summary = "add a cart item to the cart", description = "This API adds a cart item to the cart")
    @PostMapping("/{cartId}/items")
    public ResponseEntity<CartItemDto> addToCart(
            @PathVariable(name = "cartId") UUID cartId, @Valid @RequestBody AddItemToCartRequest request){
        CartItemDto cartItemDto = cartService.addToCart(cartId, request.getProductId());
        return ResponseEntity.status(HttpStatus.CREATED).body(cartItemDto);
    }

    @Operation(summary = "returns a cart", description = "This API returns a cart")
    @GetMapping("/{cartId}")
    public ResponseEntity<CartDto> getCart(@PathVariable(name = "cartId") UUID cartId){
        CartDto cartDto = cartService.getCart(cartId);
        return ResponseEntity.ok().body(cartDto);
    }

    @Operation(summary = "updates a cart item", description = "This API modifies an existing cart item from a cart")
    @PutMapping("/{cartId}/items/{productId}")
    public ResponseEntity<CartItemDto> updateCartItem(
            @PathVariable(name = "cartId") UUID cartId,
            @PathVariable(name = "productId") Long productId,
            @Valid @RequestBody UpdateCartItemRequest request){
        CartItemDto cartItemDto = cartService.updateCartItem(cartId, productId, request.getQuantity());
        return ResponseEntity.ok(cartItemDto);
    }

    @Operation(summary = "removes a cart item from the cart", description = "This API removes a cart item from the cart")
    @DeleteMapping("/{cartId}/items/{productId}")
    public ResponseEntity<Void> removeCartItem(
            @PathVariable(name = "cartId") UUID cartId,
            @PathVariable(name = "productId") Long productId){
        cartService.removeItem(cartId, productId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "clear the cart", description = "This API clears an existing cart")
    @DeleteMapping("/{cartId}/items")
    public ResponseEntity<Void> clearCart(@PathVariable(name = "cartId") UUID cartId){
        cartService.clearCart(cartId);
        return ResponseEntity.noContent().build();
    }
}
