package com.shopledger.service;

import com.shopledger.api.ApiDtos.CouponView;
import com.shopledger.api.ApiDtos.ProductView;
import com.shopledger.domain.Product;
import com.shopledger.repo.ProductRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class CatalogService {
    private final ProductRepository products;
    private final TaxService tax;
    private final CouponService coupons;
    public CatalogService(ProductRepository products, TaxService tax, CouponService coupons) {
        this.products = products; this.tax = tax; this.coupons = coupons;
    }
    public List<ProductView> products(String category, String search) {
        String query = search == null ? "" : search.trim().toLowerCase();
        return products.findAll().stream().filter(p -> category == null || category.equalsIgnoreCase("all") || p.getCategory().equalsIgnoreCase(category))
            .filter(p -> query.isEmpty() || p.getName().toLowerCase().contains(query) || p.getSku().toLowerCase().contains(query) || (p.getHsn() != null && p.getHsn().contains(query)))
            .map(this::view).toList();
    }
    public List<CouponView> coupons() { return coupons.activeCoupons(); }
    private ProductView view(Product p) {
        return new ProductView(p.getId(), p.getSku(), p.getName(), p.getCategory(), p.getUnit(), p.getHsn(),
            tax.rateForHsn(p.getHsn()), p.getPrice(), p.getStock(), p.getReserved(), p.getSellable(), p.getReorderLevel(), p.getAverageCost());
    }
}
