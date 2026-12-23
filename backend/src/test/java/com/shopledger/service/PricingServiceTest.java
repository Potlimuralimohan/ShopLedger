package com.shopledger.service;

import com.shopledger.domain.Product;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PricingServiceTest {
    private final TaxProperties rates = new TaxProperties();
    private final PricingService pricing;

    PricingServiceTest() {
        rates.setSlabs(Map.of("1006", 5, "0405", 12, "0901", 18));
        pricing = new PricingService(new CouponService(), new TaxService(rates), null);
    }

    @Test
    void calculatesGstPerLine() {
        var result = pricing.calculateResolved(List.of(
            item("Rice", "100.00", "1006", 2), item("Butter", "100.00", "0405", 1)), "").totals();
        assertEquals(new BigDecimal("300.00"), result.subtotal());
        assertEquals(new BigDecimal("22.00"), result.tax());
        assertEquals(new BigDecimal("322.00"), result.total());
    }

    @Test
    void capsCouponBeforeTax() {
        var result = pricing.calculateResolved(List.of(item("Oil", "1120.00", "0901", 2)), "SAVE10").totals();
        assertEquals(new BigDecimal("150.00"), result.discount());
        assertEquals(new BigDecimal("376.20"), result.tax());
        assertEquals(new BigDecimal("2466.20"), result.total());
    }

    @Test
    void allocatedLineDiscountsMatchTheBill() {
        var result = pricing.calculateResolved(List.of(
            item("A", "200.05", "1006", 1), item("B", "200.05", "0405", 1),
            item("C", "200.05", "0901", 1)), "SAVE10").totals();
        BigDecimal lineDiscount = result.lines().stream().map(line -> line.discount())
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(new BigDecimal("60.02"), result.discount());
        assertEquals(result.discount(), lineDiscount);
    }

    private PricingService.PricedItem item(String name, String price, String hsn, int qty) {
        Product product = new Product(name, name, "Test", "unit", hsn, new BigDecimal(price), 10, 0, 2);
        return new PricingService.PricedItem(product, qty, null);
    }
}
