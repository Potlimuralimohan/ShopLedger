package com.shopledger.api;

import com.shopledger.api.ApiDtos.*;
import com.shopledger.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {
    private final InventoryService inventory;
    public InventoryController(InventoryService inventory) { this.inventory = inventory; }
    @PostMapping("/products/{productId}/receive")
    public StockMovementView receive(@PathVariable Long productId, @Valid @RequestBody RestockRequest request) {
        return inventory.receive(productId, request);
    }
    @GetMapping("/daily")
    public DailyStockView daily(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return inventory.daily(date);
    }
    @GetMapping("/profit")
    public ProfitReportView profit(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return inventory.profit(from, to);
    }
}
