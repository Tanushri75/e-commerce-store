package com.tanushri.store.carts;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateCartItemRequest {
    @Min(value = 1, message = "Quantity can't be less than 1")
    @Max(value = 100, message = "Quantity can't be more than 100")
    @NotNull(message = "quantity can't be empty")
    private Integer quantity;
}
