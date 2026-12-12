package com.tanushri.store.carts;

import com.tanushri.store.products.Product;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Setter
@Getter
@Entity
@Table(name = "carts")
public class Cart {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "date_created", insertable = false, updatable = false)
    private LocalDate dateCreated;

    @OneToMany(mappedBy = "cart", cascade = CascadeType.MERGE, orphanRemoval = true)
    private Set<CartItem> cartItems = new LinkedHashSet<>();

    public BigDecimal getTotalPrice(){
        return cartItems.stream()
                .map(CartItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public CartItem getItems(Long productId){
        return cartItems.stream()
                .filter(item -> item.getProduct().getId().equals(productId))
                .findFirst()
                .orElse(null);
    }

    public CartItem addItem(Product product){
        CartItem cartItem = getItems(product.getId());
        if(cartItem == null){
            cartItem = new CartItem();
            cartItem.setProduct(product);
            cartItem.setQuantity(1);
            cartItem.setCart(this);
            cartItems.add(cartItem);
        }
        else{
            cartItem.setQuantity(cartItem.getQuantity() + 1);
        }
        return cartItem;
    }

    public void removeItem(Long productId){
        CartItem cartItem = getItems(productId);
        if(cartItem != null) {
            this.getCartItems().remove(cartItem);
            cartItem.setCart(null);
        }
    }

    public void clear(){
        cartItems.clear();
    }

    public boolean isEmpty(){
        return this.cartItems.isEmpty();
    }

}
