package com.facturationservice.demo;

import com.facturationservice.demo.dto.external.ProductDTO;
import com.facturationservice.demo.dto.response.InvoiceResponse;
import com.facturationservice.demo.entity.Bill;
import com.facturationservice.demo.entity.BillItem;
import com.facturationservice.demo.feign.CustomerClient;
import com.facturationservice.demo.feign.ProductClient;
import com.facturationservice.demo.repository.BillRepository;
import com.facturationservice.demo.service.BillingService;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:facturation_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "management.endpoints.web.exposure.include=health,prometheus",
        "management.endpoint.health.show-details=always"
})
class InvoiceCircuitBreakerIntegrationTest {

    @Autowired
    private BillingService billingService;

    @Autowired
    private BillRepository billRepository;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CustomerClient customerClient;

    @MockitoBean
    private ProductClient productClient;

    private Long billId;

    @BeforeEach
    void setUp() {
        reset(customerClient, productClient);
        billRepository.deleteAll();
        circuitBreakerRegistry.circuitBreaker("customerServiceCB").reset();
        circuitBreakerRegistry.circuitBreaker("productServiceCB").reset();

        ProductDTO product = new ProductDTO();
        product.setId(10L);
        product.setName("Fallback-safe product");
        product.setPrice(new BigDecimal("25.00"));
        when(productClient.getProductById(10L)).thenReturn(product);

        Bill bill = new Bill();
        bill.setBillingDate(LocalDate.now());
        bill.setCustomerId(1L);

        BillItem item = new BillItem();
        item.setProductId(10L);
        item.setQuantity(2);
        item.setUnitPrice(new BigDecimal("25.00"));
        bill.addItem(item);

        billId = billRepository.save(bill).getId();
    }

    @Test
    void circuitBreakerOpensAfterFiveFailuresAndFallbackKeepsReadWorking() throws Exception {
        when(customerClient.getCustomerById(anyLong())).thenThrow(new RuntimeException("client-service down"));

        CircuitBreaker customerBreaker = circuitBreakerRegistry.circuitBreaker("customerServiceCB");

        for (int i = 0; i < 5; i++) {
            InvoiceResponse response = billingService.getInvoiceById(billId);
            assertThat(response.getCustomer().getId()).isEqualTo(1L);
            assertThat(response.getCustomer().getName()).isEqualTo("Customer unavailable");
        }

        assertThat(customerBreaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components.db.status").value("UP"))
                .andExpect(jsonPath("$.components.diskSpace.status").value("UP"));

        mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("resilience4j_circuitbreaker_state")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name=\"customerServiceCB\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("state=\"open\"")));
    }
}
