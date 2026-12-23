package com.shopledger.service;

import com.shopledger.api.ApiDtos.CartItem;
import com.shopledger.api.ApiDtos.PriceLine;
import com.shopledger.api.ApiDtos.Totals;
import com.shopledger.domain.Product;
import com.shopledger.repo.ProductRepository;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
public class PricingService {
    public record PricedItem(Product product, int qty, PriceLine line) {}
    public record Calculation(Totals totals, List<PricedItem> items) {}
    private final CouponService coupons;
    private final TaxService tax;
    private final ProductRepository products;

    public PricingService(CouponService coupons, TaxService tax, ProductRepository products) {
        this.coupons = coupons; this.tax = tax; this.products = products;
    }

    public String validateCoupon(String code, BigDecimal subtotal) { return coupons.validate(code, subtotal); }
    public Calculation calculate(List<CartItem> cart, String code) {
        List<PricedItem> resolved = new ArrayList<>();
        for (CartItem item : cart) {
            Product product = products.findById(item.productId()).orElseThrow(() -> new IllegalArgumentException("Unknown product ID " + item.productId()));
            resolved.add(new PricedItem(product, item.qty(), null));
        }
        return calculateResolved(resolved, code);
    }

    public Calculation calculateResolved(List<PricedItem> items, String code) {
        BigDecimal subtotal = items.stream().map(i -> money(i.product().getPrice().multiply(BigDecimal.valueOf(i.qty()))))
            .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        BigDecimal discount = coupons.discount(code, subtotal);
        BigDecimal allocatedGross = BigDecimal.ZERO;
        BigDecimal allocatedDiscount = BigDecimal.ZERO;
        BigDecimal totalTax = BigDecimal.ZERO;
        List<PriceLine> lines = new ArrayList<>();
        List<PricedItem> priced = new ArrayList<>();

        for (PricedItem item : items) {
            Product product = item.product();
            BigDecimal gross = money(product.getPrice().multiply(BigDecimal.valueOf(item.qty())));
            allocatedGross = allocatedGross.add(gross);
            BigDecimal cumulativeDiscount = subtotal.signum() == 0 ? BigDecimal.ZERO
                : discount.multiply(allocatedGross).divide(subtotal, 2, RoundingMode.HALF_UP);
            BigDecimal lineDiscount = money(cumulativeDiscount.subtract(allocatedDiscount));
            allocatedDiscount = cumulativeDiscount;
            BigDecimal taxable = money(gross.subtract(lineDiscount));
            int percent = tax.rateForHsn(product.getHsn());
            BigDecimal lineTax = money(taxable.multiply(BigDecimal.valueOf(percent)).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP));
            BigDecimal net = money(taxable.add(lineTax));
            totalTax = money(totalTax.add(lineTax));
            PriceLine line = new PriceLine(product.getId(), product.getName(), product.getHsn(), item.qty(), percent,
                gross, lineDiscount, taxable, lineTax, net);
            lines.add(line);
            priced.add(new PricedItem(product, item.qty(), line));
        }
        BigDecimal cgst = money(totalTax.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP));
        BigDecimal sgst = money(totalTax.subtract(cgst));
        BigDecimal taxable = money(subtotal.subtract(discount));
        Totals totals = new Totals(subtotal, discount, taxable, totalTax, cgst, sgst,
            money(taxable.add(totalTax)), List.copyOf(lines));
        return new Calculation(totals, List.copyOf(priced));
    }
    public static BigDecimal money(BigDecimal amount) { return amount.setScale(2, RoundingMode.HALF_UP); }
}
