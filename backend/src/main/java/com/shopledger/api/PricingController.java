package com.shopledger.api;

import com.shopledger.api.ApiDtos.PreviewRequest;
import com.shopledger.api.ApiDtos.PreviewView;
import com.shopledger.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pricing")
public class PricingController {
    private final OrderService orders;
    public PricingController(OrderService orders) { this.orders = orders; }
    @PostMapping("/preview") public PreviewView preview(@Valid @RequestBody PreviewRequest request) { return orders.preview(request); }
}
