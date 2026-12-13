package com.tanushri.store.products;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class RegisterProductRequest {

    @NotNull(message = "name can't be empty")
    private String name;
    @NotNull(message = "description can't be empty")
    private String description;
    @NotNull(message = "price can't be empty")
    @Min(value = 1, message = "price can't be less than 1")
    private BigDecimal price;
    @NotNull(message = "category can't be empty")
    private Byte categoryId;
}
