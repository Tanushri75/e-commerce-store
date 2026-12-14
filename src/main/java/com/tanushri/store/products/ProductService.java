package com.tanushri.store.products;

import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@AllArgsConstructor
@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;
    private final CategoryRepository categoryRepository;

    public List<ProductDto> getAllProducts(Byte categoryId) {
        if (Objects.nonNull(categoryId)) {
            return productRepository.findByCategoryId(categoryId)
                    .stream()
                    .map(productMapper::toDto)
                    .toList();
        }

        return productRepository.findAllWithCategory()
                .stream()
                .map(productMapper::toDto)
                .toList();
    }

    public ProductDto getProduct(Long id) {
        return productRepository.findById(id)
                .map(productMapper::toDto)
                .orElse(null);
    }

    public ProductDto createProduct(RegisterProductRequest request) {
        Category category = categoryRepository.findById(request.getCategoryId()).orElse(null);
        if(Objects.nonNull(category)) {
            Product product = productMapper.toEntity(request);
            product.setCategory(category);
            productRepository.save(product);
            return productMapper.toDto(product);
        }
        return null;
    }

    public UpdateProductResult updateProduct(Long id, UpdateProductRequest request) {
        Product product = productRepository.findById(id).orElse(null);
        Category category = categoryRepository.findById(request.getCategoryId()).orElse(null);

        if (Objects.isNull(category)) {
            return UpdateProductResult.CATEGORY_NOT_FOUND;
        }
        if (Objects.nonNull(product)) {
            productMapper.update(request, product);
            product.setCategory(category);
            productRepository.save(product);
            return UpdateProductResult.SUCCESS;
        }
        return UpdateProductResult.PRODUCT_NOT_FOUND;
    }

    public boolean deleteProduct(Long id) {
        Product product = productRepository.findById(id).orElse(null);
        if (Objects.nonNull(product)) {
            productRepository.delete(product);
            return true;
        }
        return false;
    }

    public enum UpdateProductResult {
        SUCCESS,
        CATEGORY_NOT_FOUND,
        PRODUCT_NOT_FOUND
    }
}

