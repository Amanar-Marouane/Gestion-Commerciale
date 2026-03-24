package com.productservice.demo.service;

import com.productservice.demo.dto.ProductRequest;
import com.productservice.demo.dto.ProductResponse;
import java.util.List;

public interface ProductService {
    ProductResponse createProduct(ProductRequest request);
    List<ProductResponse> getAllProducts();
    ProductResponse getProductById(Long id);
    void decrementStock(Long id, Integer quantity);
}
