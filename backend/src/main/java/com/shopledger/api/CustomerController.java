package com.shopledger.api;

import com.shopledger.api.ApiDtos.*;
import com.shopledger.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {
    private final CustomerService service;
    public CustomerController(CustomerService service) { this.service = service; }
    @GetMapping public Map<String, Object> list() {
        return Map.of("customers", service.customers(), "settlements", service.settlements());
    }
    @PostMapping("/{id}/settle")
    public SettlementResult settle(@PathVariable Long id, @Valid @RequestBody SettlementRequest request) {
        return service.settle(id, request);
    }
}
