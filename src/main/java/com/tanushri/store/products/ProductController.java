package com.tanushri.store.products;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.Objects;

@AllArgsConstructor
@RequestMapping("/products")
@RestController
public class ProductController {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;
    private final CategoryRepository categoryRepository;

    @GetMapping
    public ResponseEntity<List<ProductDto>> getAllProducts(@RequestParam(required = false, name = "categoryId") Byte categoryId){
        List<ProductDto> products;
        if(categoryId != null){
            products = productRepository.findByCategoryId(categoryId)
                    .stream()
                    .map(productMapper::toDto)
                    .toList();
        }
        else{
            products = productRepository.findAllWithCategory()
                    .stream()
                    .map(productMapper::toDto)
                    .toList();
        }
        return ResponseEntity.ok(products);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductDto> getProduct(@PathVariable(name = "id") Long id){
        return productRepository.findById(id)
                .map(product -> ResponseEntity.ok(productMapper.toDto(product)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<ProductDto> createProduct(@Valid @RequestBody RegisterProductRequest productRequest,
                                                    UriComponentsBuilder uriBuilder){
        Category category = categoryRepository.findById(productRequest.getCategoryId()).orElse(null);
        if(category == null)
            return ResponseEntity.badRequest().build();
        Product product = productMapper.toEntity(productRequest);
        product.setCategory(category);
        productRepository.save(product);
        URI uri = uriBuilder.path("/products/{id}").buildAndExpand(product.getId()).toUri();
        return ResponseEntity.created(uri).body(productMapper.toDto(product));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> updateProduct(
            @PathVariable(name = "id") Long id,
            @Valid @RequestBody UpdateProductRequest request){
        Product product = productRepository.findById(id)
                .orElse(null);
        Category category = categoryRepository.findById(request.getCategoryId()).orElse(null);
        if(category == null)
            return ResponseEntity.badRequest().build();
        if(Objects.nonNull(product)){
            productMapper.update(request, product);
            product.setCategory(category);
            productRepository.save(product);
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.notFound().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable(name = "id") Long id){
        Product product = productRepository.findById(id).orElse(null);
        if(Objects.nonNull(product)){
            productRepository.delete(product);
            return  ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }
}
