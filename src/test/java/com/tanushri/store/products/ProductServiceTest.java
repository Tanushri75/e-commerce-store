package com.tanushri.store.products;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock private ProductRepository productRepository;
    @Mock private ProductMapper productMapper;
    @Mock private CategoryRepository categoryRepository;

    private ProductService service;

    @BeforeEach
    void setUp() {
        service = new ProductService(productRepository, productMapper, categoryRepository);
    }

    @Test
    void shouldGetAllProductsWithoutCategoryFilter() {
        var product = new Product();
        var dto = productDto(1L);
        when(productRepository.findAllWithCategory()).thenReturn(List.of(product));
        when(productMapper.toDto(product)).thenReturn(dto);

        var result = service.getAllProducts(null);

        assertEquals(List.of(dto), result);
        verify(productRepository).findAllWithCategory();
        verify(productRepository, never()).findByCategoryId(any());
    }

    @Test
    void shouldGetAllProductsForCategory() {
        var product = new Product();
        var dto = productDto(2L);
        when(productRepository.findByCategoryId((byte) 2)).thenReturn(List.of(product));
        when(productMapper.toDto(product)).thenReturn(dto);

        assertEquals(List.of(dto), service.getAllProducts((byte) 2));

        verify(productRepository).findByCategoryId((byte) 2);
        verify(productRepository, never()).findAllWithCategory();
    }

    @Test
    void shouldGetProductWhenProductExists() {
        var product = new Product();
        var dto = productDto(7L);
        when(productRepository.findById(7L)).thenReturn(Optional.of(product));
        when(productMapper.toDto(product)).thenReturn(dto);

        assertSame(dto, service.getProduct(7L));
    }

    @Test
    void shouldReturnNullWhenProductDoesNotExist() {
        when(productRepository.findById(7L)).thenReturn(Optional.empty());

        assertNull(service.getProduct(7L));
    }

    @Test
    void shouldCreateProductWhenCategoryExists() {
        var request = registerRequest(BigDecimal.valueOf(99), (byte) 1);
        var category = new Category();
        category.setId((byte) 1);
        var product = new Product();
        var dto = productDto(42L);
        when(categoryRepository.findById((byte) 1)).thenReturn(Optional.of(category));
        when(productMapper.toEntity(request)).thenReturn(product);
        when(productMapper.toDto(product)).thenReturn(dto);

        var result = service.createProduct(request);

        assertSame(dto, result);
        assertSame(category, product.getCategory());
        verify(productRepository).save(product);
        verify(categoryRepository).findById((byte) 1);
    }

    @Test
    void shouldReturnNullWhenCreateCategoryDoesNotExist() {
        var request = registerRequest(BigDecimal.valueOf(99), (byte) 99);
        when(categoryRepository.findById((byte) 99)).thenReturn(Optional.empty());

        assertNull(service.createProduct(request));

        verify(productMapper, never()).toEntity(any());
        verify(productRepository, never()).save(any());
    }

    @Test
    void shouldUpdateProductWhenProductAndCategoryExist() {
        var product = new Product();
        var category = new Category();
        var request = updateRequest(BigDecimal.valueOf(100), (byte) 1);
        when(productRepository.findById(3L)).thenReturn(Optional.of(product));
        when(categoryRepository.findById((byte) 1)).thenReturn(Optional.of(category));

        var result = service.updateProduct(3L, request);

        assertEquals(ProductService.UpdateProductResult.SUCCESS, result);
        verify(productMapper).update(request, product);
        assertSame(category, product.getCategory());
        verify(productRepository).save(product);
    }

    @Test
    void shouldReturnCategoryNotFoundWhenUpdatingAndCategoryDoesNotExist() {
        var request = updateRequest(BigDecimal.valueOf(100), (byte) 99);
        when(productRepository.findById(3L)).thenReturn(Optional.empty());
        when(categoryRepository.findById((byte) 99)).thenReturn(Optional.empty());

        var result = service.updateProduct(3L, request);

        assertEquals(ProductService.UpdateProductResult.CATEGORY_NOT_FOUND, result);
        verify(productMapper, never()).update(any(), any());
        verify(productRepository, never()).save(any());
    }

    @Test
    void shouldReturnProductNotFoundWhenUpdatingMissingProduct() {
        var category = new Category();
        var request = updateRequest(BigDecimal.valueOf(100), (byte) 1);
        when(productRepository.findById(3L)).thenReturn(Optional.empty());
        when(categoryRepository.findById((byte) 1)).thenReturn(Optional.of(category));

        var result = service.updateProduct(3L, request);

        assertEquals(ProductService.UpdateProductResult.PRODUCT_NOT_FOUND, result);
        verify(productMapper, never()).update(any(), any());
        verify(productRepository, never()).save(any());
    }

    @Test
    void shouldDeleteProductWhenProductExists() {
        var product = new Product();
        when(productRepository.findById(9L)).thenReturn(Optional.of(product));

        assertTrue(service.deleteProduct(9L));

        verify(productRepository).delete(product);
    }

    @Test
    void shouldReturnFalseWhenDeletingMissingProduct() {
        when(productRepository.findById(9L)).thenReturn(Optional.empty());

        assertFalse(service.deleteProduct(9L));

        verify(productRepository, never()).delete(any());
    }

    @Test
    void shouldPropagateRepositoryFailureWhenListingProducts() {
        when(productRepository.findAllWithCategory()).thenThrow(new RuntimeException("database unavailable"));

        assertThrows(RuntimeException.class, () -> service.getAllProducts(null));
    }

    private static RegisterProductRequest registerRequest(BigDecimal price, Byte categoryId) {
        var request = new RegisterProductRequest();
        request.setName("Phone");
        request.setDescription("Phone description");
        request.setPrice(price);
        request.setCategoryId(categoryId);
        return request;
    }

    private static UpdateProductRequest updateRequest(BigDecimal price, Byte categoryId) {
        var request = new UpdateProductRequest();
        request.setName("Phone");
        request.setDescription("Phone description");
        request.setPrice(price);
        request.setCategoryId(categoryId);
        return request;
    }

    private static ProductDto productDto(Long id) {
        var dto = new ProductDto();
        dto.setId(id);
        dto.setName("Phone");
        dto.setDescription("Phone description");
        dto.setPrice(BigDecimal.valueOf(99));
        dto.setCategoryId((byte) 1);
        return dto;
    }
}


