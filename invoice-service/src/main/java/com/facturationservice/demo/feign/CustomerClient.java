package com.facturationservice.demo.feign;

import com.facturationservice.demo.dto.external.CustomerDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "${services.client.name:client-service}",
        url = "${services.client.url:http://localhost:8080}",
        path = "/api/clients"
)
public interface CustomerClient {

    @GetMapping("/{id}")
    CustomerDTO getCustomerById(@PathVariable("id") Long id);
}
