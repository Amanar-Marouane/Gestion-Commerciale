package com.facturationservice.demo.service;

import com.facturationservice.demo.dto.external.CustomerDTO;
import com.facturationservice.demo.dto.external.ProductDTO;

public interface InvoiceRemoteLookupService {

    CustomerDTO getCustomerForCreate(Long customerId);

    ProductDTO getProductForCreate(Long productId);

    CustomerDTO getCustomerForRead(Long customerId);

    ProductDTO getProductForRead(Long productId);
}
