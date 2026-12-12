package com.tanushri.store.carts;

import com.tanushri.store.products.Product;
import com.tanushri.store.products.ProductNotFoundException;
import com.tanushri.store.products.ProductRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@AllArgsConstructor
@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartMapper cartMapper;
    private final ProductRepository productRepository;

    public CartDto createCart(){
        Cart cart = new Cart();
        cartRepository.save(cart);
        return cartMapper.toDto(cart);
    }

    public CartItemDto addToCart(UUID cartId, Long productId){
        Cart cart = cartRepository.findById(cartId).orElse(null);
        if(cart == null)
            throw new CartNotFoundException();
        Product product = productRepository.findById(productId).orElse(null);
        if(product == null)
            throw new ProductNotFoundException();
        CartItem cartItem = cart.addItem(product);
        cartRepository.save(cart);
        return cartMapper.toDto(cartItem);
    }

    public CartDto getCart(UUID cartId){
        Cart cart = cartRepository.findById(cartId).orElse(null);
        if(cart == null)
            throw new CartNotFoundException();
        CartDto cartDto = cartMapper.toDto(cart);
        cartDto.setTotalPrice(cartDto.getTotalPrice());
        return cartDto;
    }

    public CartItemDto updateCartItem(UUID cartId, Long productId, Integer quantity){
        Cart cart = cartRepository.findById(cartId).orElse(null);
        if(cart == null){
            throw new CartNotFoundException();
        }

        CartItem cartItem = cart.getItems(productId);

        if(cartItem != null)
            cartItem.setQuantity(quantity);
        else
            throw new ProductNotFoundException();
        cartRepository.save(cart);
        return cartMapper.toDto(cartItem);
    }

    public void removeItem(UUID cartId, Long productId){
        Cart cart = cartRepository.findById(cartId).orElse(null);
        if(cart == null)
            throw new CartNotFoundException();
        cart.removeItem(productId);
        cartRepository.save(cart);
    }

    public void clearCart(UUID cartId){
        Cart cart = cartRepository.findById(cartId).orElse(null);
        if(cart == null)
            throw new CartNotFoundException();
        cart.clear();
        cartRepository.save(cart);
    }

}
