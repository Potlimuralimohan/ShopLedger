package com.shopledger.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "stock_movements")
public class StockMovement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) private Product product;
    @Column(nullable = false) private String type;
    @Column(nullable = false) private int quantity;
    @Column(nullable = false) private int stockAfter;
    @Column(precision = 12, scale = 2) private BigDecimal unitCost;
    private Long orderId;
    @Column(nullable = false) private LocalDateTime occurredAt = LocalDateTime.now();

    protected StockMovement() {}
    public StockMovement(Product product, String type, int quantity, int stockAfter, BigDecimal unitCost, Long orderId) {
        this.product = product; this.type = type; this.quantity = quantity; this.stockAfter = stockAfter;
        this.unitCost = unitCost; this.orderId = orderId;
    }
    public Long getId() { return id; }
    public Product getProduct() { return product; }
    public String getType() { return type; }
    public int getQuantity() { return quantity; }
    public int getStockAfter() { return stockAfter; }
    public BigDecimal getUnitCost() { return unitCost; }
    public Long getOrderId() { return orderId; }
    public LocalDateTime getOccurredAt() { return occurredAt; }
}
