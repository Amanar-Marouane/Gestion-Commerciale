package com.facturationservice.demo.service;

import com.facturationservice.demo.dto.request.CreateInvoiceRequest;
import com.facturationservice.demo.dto.response.InvoiceResponse;

import java.util.List;

public interface BillingService {

    InvoiceResponse createInvoice(CreateInvoiceRequest request);

    InvoiceResponse getInvoiceById(Long id);

    List<InvoiceResponse> getAllInvoices();
}
