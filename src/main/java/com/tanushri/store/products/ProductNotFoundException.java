package com.tanushri.store.products;

public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException() {
        super("Product not found in the cart");
    }
}
