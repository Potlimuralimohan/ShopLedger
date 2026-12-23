package com.shopledger.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "products")
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true) private String sku;
    @Column(nullable = false) private String name;
    private String category;
    private String unit;
    private String hsn;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal price;
    @Column(precision = 12, scale = 2) private BigDecimal averageCost;
    @Column(nullable = false) private int stock;
    @Column(nullable = false) private int reserved;
    @Column(nullable = false) private int reorderLevel;
    @Version private long version;

    protected Product() {}

    public Product(String sku, String name, String category, String unit, String hsn,
                   BigDecimal price, int stock, int reserved, int reorderLevel) {
        this.sku = sku; this.name = name; this.category = category; this.unit = unit;
        this.hsn = hsn; this.price = price; this.stock = stock; this.reserved = reserved;
        this.reorderLevel = reorderLevel;
    }

    public Long getId() { return id; }
    public String getSku() { return sku; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getUnit() { return unit; }
    public String getHsn() { return hsn; }
    public BigDecimal getPrice() { return price; }
    public BigDecimal getAverageCost() { return averageCost; }
    public int getStock() { return stock; }
    public int getReserved() { return reserved; }
    public int getReorderLevel() { return reorderLevel; }
    public int getSellable() { return Math.max(0, stock - reserved); }
    public void removeStock(int qty) { stock -= qty; }
    public void restoreStock(int qty) { stock += qty; }
    public void receiveStock(int qty, BigDecimal unitCost, BigDecimal openingUnitCost) {
        if (averageCost == null && stock > 0) {
            if (openingUnitCost == null) throw new IllegalArgumentException("Enter the unit cost for existing stock before receiving new stock");
            averageCost = openingUnitCost;
        }
        if (averageCost == null) averageCost = unitCost;
        BigDecimal oldValue = averageCost.multiply(BigDecimal.valueOf(stock));
        BigDecimal newValue = unitCost.multiply(BigDecimal.valueOf(qty));
        int nextStock = stock + qty;
        averageCost = nextStock == 0 ? BigDecimal.ZERO : oldValue.add(newValue)
            .divide(BigDecimal.valueOf(nextStock), 2, java.math.RoundingMode.HALF_UP);
        stock = nextStock;
    }
}
