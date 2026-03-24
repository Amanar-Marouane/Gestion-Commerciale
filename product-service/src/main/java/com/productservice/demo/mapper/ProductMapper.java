package com.productservice.demo.mapper;

import com.productservice.demo.dto.ProductRequest;
import com.productservice.demo.dto.ProductResponse;
import com.productservice.demo.entity.Product;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface ProductMapper {
    ProductResponse toResponse(Product product);
    Product toEntity(ProductRequest request);
}
