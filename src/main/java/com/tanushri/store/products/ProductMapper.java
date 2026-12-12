package com.tanushri.store.products;

import com.tanushri.store.carts.ProductDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface ProductMapper {

    @Mapping(source = "category.id", target = "categoryId")
    com.tanushri.store.products.ProductDto toDto(Product product);
    Product toEntity(RegisterProductRequest productRequest);
    @Mapping(target = "id", ignore = true)
    void update(UpdateProductRequest request, @MappingTarget Product product);

    ProductDto toCartProductDto(com.tanushri.store.products.ProductDto productDto);

}
