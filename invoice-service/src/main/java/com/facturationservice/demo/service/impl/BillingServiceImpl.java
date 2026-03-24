package com.facturationservice.demo.service.impl;

import com.facturationservice.demo.dto.external.CustomerDTO;
import com.facturationservice.demo.dto.external.ProductDTO;
import com.facturationservice.demo.dto.request.CreateInvoiceItemRequest;
import com.facturationservice.demo.dto.request.CreateInvoiceRequest;
import com.facturationservice.demo.dto.response.InvoiceItemResponse;
import com.facturationservice.demo.dto.response.InvoiceResponse;
import com.facturationservice.demo.entity.Bill;
import com.facturationservice.demo.entity.BillItem;
import com.facturationservice.demo.exception.ExternalServiceException;
import com.facturationservice.demo.exception.InvoiceNotFoundException;
import com.facturationservice.demo.repository.BillRepository;
import com.facturationservice.demo.service.BillingService;
import com.facturationservice.demo.service.InvoiceRemoteLookupService;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class BillingServiceImpl implements BillingService {

    private final BillRepository billRepository;
    private final InvoiceRemoteLookupService remoteLookupService;
    private final MeterRegistry meterRegistry;
    private final Counter invoiceCounter;
    private final Timer invoiceTimer;

    public BillingServiceImpl(BillRepository billRepository,
                              InvoiceRemoteLookupService remoteLookupService,
                              MeterRegistry meterRegistry) {
        this.billRepository = billRepository;
        this.remoteLookupService = remoteLookupService;
        this.meterRegistry = meterRegistry;
        this.invoiceCounter = Counter.builder("factures_creees_total")
                .description("Nombre total de factures créées")
                .register(meterRegistry);
        this.invoiceTimer = Timer.builder("facture_creation_duration_seconds")
                .description("Durée de création d’une facture")
                .register(meterRegistry);
    }

    @Override
    @Transactional
    public InvoiceResponse createInvoice(CreateInvoiceRequest request) {
        Timer.Sample sample = Timer.start(meterRegistry);
        try {
            CustomerDTO customer = remoteLookupService.getCustomerForCreate(request.getCustomerId());

            Bill bill = new Bill();
            bill.setBillingDate(LocalDate.now());
            bill.setCustomerId(request.getCustomerId());

            Map<Long, ProductDTO> productCache = new HashMap<>();
            for (CreateInvoiceItemRequest itemRequest : request.getItems()) {
                ProductDTO product = productCache.computeIfAbsent(
                        itemRequest.getProductId(),
                        remoteLookupService::getProductForCreate
                );

                if (product.getPrice() == null) {
                    throw new ExternalServiceException("Product price is missing for productId: " + itemRequest.getProductId());
                }

                BillItem billItem = new BillItem();
                billItem.setProductId(itemRequest.getProductId());
                billItem.setQuantity(itemRequest.getQuantity());
                billItem.setUnitPrice(product.getPrice());
                bill.addItem(billItem);
            }

            Bill savedBill = billRepository.save(bill);
            invoiceCounter.increment();
            InvoiceResponse response = toInvoiceResponse(savedBill, customer, productCache);
            sample.stop(invoiceTimer);
            return response;
        } catch (Exception e) {
            sample.stop(invoiceTimer);
            throw e;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public InvoiceResponse getInvoiceById(Long id) {
        Bill bill = billRepository.findByIdWithItems(id)
                .orElseThrow(() -> new InvoiceNotFoundException(id));

        CustomerDTO customer = remoteLookupService.getCustomerForRead(bill.getCustomerId());
        Map<Long, ProductDTO> products = loadProductsForBillItems(bill.getItems());
        return toInvoiceResponse(bill, customer, products);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InvoiceResponse> getAllInvoices() {
        List<Bill> bills = billRepository.findAllWithItems();
        Map<Long, CustomerDTO> customerCache = new HashMap<>();
        Map<Long, ProductDTO> productCache = new HashMap<>();
        List<InvoiceResponse> responses = new ArrayList<>();

        for (Bill bill : bills) {
            CustomerDTO customer = customerCache.computeIfAbsent(
                    bill.getCustomerId(),
                    remoteLookupService::getCustomerForRead
            );
            for (BillItem item : bill.getItems()) {
                productCache.computeIfAbsent(item.getProductId(), remoteLookupService::getProductForRead);
            }
            responses.add(toInvoiceResponse(bill, customer, productCache));
        }

        return responses;
    }

    private InvoiceResponse toInvoiceResponse(Bill bill, CustomerDTO customer, Map<Long, ProductDTO> productMap) {
        List<InvoiceItemResponse> itemResponses = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (BillItem item : bill.getItems()) {
            InvoiceItemResponse itemResponse = new InvoiceItemResponse();
            itemResponse.setId(item.getId());
            itemResponse.setProductId(item.getProductId());
            itemResponse.setQuantity(item.getQuantity());
            itemResponse.setUnitPrice(item.getUnitPrice());
            itemResponse.setProduct(productMap.get(item.getProductId()));

            BigDecimal lineTotal = item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            itemResponse.setLineTotal(lineTotal);
            total = total.add(lineTotal);

            itemResponses.add(itemResponse);
        }

        InvoiceResponse response = new InvoiceResponse();
        response.setId(bill.getId());
        response.setBillingDate(bill.getBillingDate());
        response.setCustomerId(bill.getCustomerId());
        response.setCustomer(customer);
        response.setItems(itemResponses);
        response.setTotal(total);
        return response;
    }

    private Map<Long, ProductDTO> loadProductsForBillItems(List<BillItem> items) {
        Map<Long, ProductDTO> productMap = new HashMap<>();
        for (BillItem item : items) {
            productMap.computeIfAbsent(item.getProductId(), remoteLookupService::getProductForRead);
        }
        return productMap;
    }
}
