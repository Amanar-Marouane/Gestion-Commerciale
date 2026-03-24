package com.facturationservice.demo.service.impl;

import com.facturationservice.demo.dto.external.CustomerDTO;
import com.facturationservice.demo.dto.external.ProductDTO;
import com.facturationservice.demo.exception.CustomerNotFoundException;
import com.facturationservice.demo.exception.ExternalServiceException;
import com.facturationservice.demo.exception.ProductNotFoundException;
import com.facturationservice.demo.feign.CustomerClient;
import com.facturationservice.demo.feign.ProductClient;
import com.facturationservice.demo.service.InvoiceRemoteLookupService;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Service;

@Service
public class InvoiceRemoteLookupServiceImpl implements InvoiceRemoteLookupService {

    private final CustomerClient customerClient;
    private final ProductClient productClient;

    public InvoiceRemoteLookupServiceImpl(CustomerClient customerClient, ProductClient productClient) {
        this.customerClient = customerClient;
        this.productClient = productClient;
    }

    @Override
    @CircuitBreaker(name = "customerServiceCB", fallbackMethod = "customerCreateFallback")
    public CustomerDTO getCustomerForCreate(Long customerId) {
        return fetchCustomer(customerId);
    }

    @Override
    @CircuitBreaker(name = "productServiceCB", fallbackMethod = "productCreateFallback")
    public ProductDTO getProductForCreate(Long productId) {
        return fetchProduct(productId);
    }

    @Override
    @CircuitBreaker(name = "customerServiceCB", fallbackMethod = "customerReadFallback")
    public CustomerDTO getCustomerForRead(Long customerId) {
        return fetchCustomer(customerId);
    }

    @Override
    @CircuitBreaker(name = "productServiceCB", fallbackMethod = "productReadFallback")
    public ProductDTO getProductForRead(Long productId) {
        return fetchProduct(productId);
    }

    private CustomerDTO fetchCustomer(Long customerId) {
        try {
            return customerClient.getCustomerById(customerId);
        } catch (FeignException.NotFound ex) {
            throw new CustomerNotFoundException(customerId);
        } catch (FeignException ex) {
            throw new ExternalServiceException("Error while calling client-service for customerId: " + customerId, ex);
        }
    }

    private ProductDTO fetchProduct(Long productId) {
        try {
            return productClient.getProductById(productId);
        } catch (FeignException.NotFound ex) {
            throw new ProductNotFoundException(productId);
        } catch (FeignException ex) {
            throw new ExternalServiceException("Error while calling product-service for productId: " + productId, ex);
        }
    }

    public CustomerDTO customerCreateFallback(Long customerId, Throwable throwable) {
        throw new ExternalServiceException(
                "client-service is unavailable while creating invoice for customerId: " + customerId,
                throwable
        );
    }

    public ProductDTO productCreateFallback(Long productId, Throwable throwable) {
        throw new ExternalServiceException(
                "product-service is unavailable while creating invoice for productId: " + productId,
                throwable
        );
    }

    public CustomerDTO customerReadFallback(Long customerId, Throwable throwable) {
        CustomerDTO customer = new CustomerDTO();
        customer.setId(customerId);
        customer.setName("Customer unavailable");
        customer.setEmail("unavailable@fallback.local");
        customer.setPhone("N/A");
        return customer;
    }

    public ProductDTO productReadFallback(Long productId, Throwable throwable) {
        ProductDTO product = new ProductDTO();
        product.setId(productId);
        product.setName("Product unavailable");
        product.setDescription("Fallback response because product-service is unavailable");
        return product;
    }
}
