package com.shopledger.domain;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProductTest {
    @Test
    void receivesStockAtWeightedAverageCost() {
        Product product = new Product("RICE", "Rice", "Staples", "bag", "1006", new BigDecimal("640.00"), 18, 0, 5);
        product.receiveStock(10, new BigDecimal("660.00"), new BigDecimal("300.00"));
        assertEquals(28, product.getStock());
        assertEquals(new BigDecimal("428.57"), product.getAverageCost());
    }

    @Test
    void requiresCostForExistingStock() {
        Product product = new Product("RICE", "Rice", "Staples", "bag", "1006", new BigDecimal("640.00"), 18, 0, 5);
        assertThrows(IllegalArgumentException.class, () -> product.receiveStock(10, new BigDecimal("660.00"), null));
        assertEquals(18, product.getStock());
    }
}
