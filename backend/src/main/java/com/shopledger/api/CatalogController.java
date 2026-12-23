package com.shopledger.api;

import com.shopledger.api.ApiDtos.CouponView;
import com.shopledger.api.ApiDtos.ProductView;
import com.shopledger.service.CatalogService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api")
public class CatalogController {
    private final CatalogService catalog;
    public CatalogController(CatalogService catalog) { this.catalog = catalog; }
    @GetMapping("/products") public List<ProductView> products(@RequestParam(required = false) String category,
                                                                  @RequestParam(required = false) String search) {
        return catalog.products(category, search);
    }
    @GetMapping("/coupons") public List<CouponView> coupons() { return catalog.coupons(); }
}
