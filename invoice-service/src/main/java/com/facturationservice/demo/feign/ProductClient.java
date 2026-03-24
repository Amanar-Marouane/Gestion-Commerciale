package com.facturationservice.demo.feign;

import com.facturationservice.demo.dto.external.ProductDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "${services.product.name:product-service}",
        url = "${services.product.url:http://localhost:8083}",
        path = "/api/produits"
)
public interface ProductClient {

    @GetMapping("/{id}")
    ProductDTO getProductById(@PathVariable("id") Long id);
}
