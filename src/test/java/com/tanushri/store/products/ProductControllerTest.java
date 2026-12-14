package com.tanushri.store.products;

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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ProductControllerTest {

    @Mock private ProductService productService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ProductController(productService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldGetAllProductsWhenCategoryIsNotProvided() throws Exception {
        var dto = productDto(1L, "Phone", "Phone description", BigDecimal.valueOf(99), (byte) 1);
        when(productService.getAllProducts(null)).thenReturn(List.of(dto));

        mockMvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));

        verify(productService).getAllProducts(null);
    }

    @Test
    void shouldGetAllProductsForCategory() throws Exception {
        when(productService.getAllProducts((byte) 2)).thenReturn(List.of());

        mockMvc.perform(get("/products").param("categoryId", "2"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(productService).getAllProducts((byte) 2);
    }

    @Test
    void shouldGetProductWhenProductExists() throws Exception {
        var dto = productDto(7L, "Phone", "Phone description", BigDecimal.valueOf(99), (byte) 1);
        when(productService.getProduct(7L)).thenReturn(dto);

        mockMvc.perform(get("/products/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7));

        verify(productService).getProduct(7L);
    }

    @Test
    void shouldReturnNotFoundWhenProductDoesNotExist() throws Exception {
        when(productService.getProduct(7L)).thenReturn(null);

        mockMvc.perform(get("/products/7"))
                .andExpect(status().isNotFound());

        verify(productService).getProduct(7L);
    }

    @Test
    void shouldCreateProductAndReturnCreatedWhenServiceSucceeds() throws Exception {
        var dto = productDto(42L, "Phone", "Phone description", BigDecimal.valueOf(99), (byte) 1);
        when(productService.createProduct(any(RegisterProductRequest.class))).thenReturn(dto);

        mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson("Phone", "Phone description", "99", 1)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/products/42"))
                .andExpect(jsonPath("$.id").value(42));

        verify(productService).createProduct(argThat(request ->
                "Phone".equals(request.getName())
                        && "Phone description".equals(request.getDescription())
                        && request.getPrice().compareTo(BigDecimal.valueOf(99)) == 0));
    }

    @Test
    void shouldRejectCreateWhenRequiredFieldsAreMissing() throws Exception {
        mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    void shouldRejectCreateWhenPriceIsBelowMinimum() throws Exception {
        mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson("Phone", "Phone description", "0", 1)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    void shouldRejectCreateWhenJsonIsMalformed() throws Exception {
        mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid Request Body"));
    }

    @Test
    void shouldRejectCreateWhenCategoryDoesNotExist() throws Exception {
        when(productService.createProduct(any(RegisterProductRequest.class))).thenReturn(null);

        mockMvc.perform(post("/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson("Phone", "Phone description", "99", 99)))
                .andExpect(status().isBadRequest());

        verify(productService).createProduct(any(RegisterProductRequest.class));
    }

    @Test
    void shouldUpdateProductAndReturnOkWhenServiceSucceeds() throws Exception {
        when(productService.updateProduct(eq(3L), any(UpdateProductRequest.class)))
                .thenReturn(ProductService.UpdateProductResult.SUCCESS);

        mockMvc.perform(put("/products/3")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson("Updated", "Updated description", "100", 1)))
                .andExpect(status().isOk());

        verify(productService).updateProduct(eq(3L), argThat(request ->
                "Updated".equals(request.getName())
                        && "Updated description".equals(request.getDescription())
                        && request.getPrice().compareTo(BigDecimal.valueOf(100)) == 0));
    }

    @Test
    void shouldReturnBadRequestWhenUpdateCategoryDoesNotExist() throws Exception {
        when(productService.updateProduct(eq(3L), any(UpdateProductRequest.class)))
                .thenReturn(ProductService.UpdateProductResult.CATEGORY_NOT_FOUND);

        mockMvc.perform(put("/products/3")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson("Updated", "Updated description", "100", 99)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturnNotFoundWhenUpdatingMissingProduct() throws Exception {
        when(productService.updateProduct(eq(3L), any(UpdateProductRequest.class)))
                .thenReturn(ProductService.UpdateProductResult.PRODUCT_NOT_FOUND);

        mockMvc.perform(put("/products/3")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson("Updated", "Updated description", "100", 1)))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectUpdateWhenPriceIsBelowMinimum() throws Exception {
        mockMvc.perform(put("/products/3")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson("Updated", "Updated description", "0", 1)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    void shouldDeleteProductAndReturnNoContentWhenServiceSucceeds() throws Exception {
        when(productService.deleteProduct(9L)).thenReturn(true);

        mockMvc.perform(delete("/products/9"))
                .andExpect(status().isNoContent());

        verify(productService).deleteProduct(9L);
    }

    @Test
    void shouldReturnNotFoundWhenDeleteServiceDoesNotFindProduct() throws Exception {
        when(productService.deleteProduct(9L)).thenReturn(false);

        mockMvc.perform(delete("/products/9"))
                .andExpect(status().isNotFound());

        verify(productService).deleteProduct(9L);
    }

    @Test
    void shouldPropagateServiceFailureWhenListingProducts() {
        when(productService.getAllProducts(null)).thenThrow(new RuntimeException("database unavailable"));

        var exception = assertThrows(jakarta.servlet.ServletException.class,
                () -> mockMvc.perform(get("/products")));

        assertInstanceOf(RuntimeException.class, exception.getCause());
    }

    private static ProductDto productDto(Long id, String name, String description, BigDecimal price, Byte categoryId) {
        var dto = new ProductDto();
        dto.setId(id);
        dto.setName(name);
        dto.setDescription(description);
        dto.setPrice(price);
        dto.setCategoryId(categoryId);
        return dto;
    }

    private static String validJson(String name, String description, String price, int categoryId) {
        return "{" +
                "\"name\":" + "\"" + name + "\"" + "," +
                "\"description\":" + "\"" + description + "\"" + "," +
                "\"price\":" + price + "," +
                "\"categoryId\":" + categoryId + "}";
    }
}
