package com.shopledger.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "order_items")
public class OrderLine {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) private SalesOrder order;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) private Product product;
    @Column(nullable = false) private String sku;
    @Column(nullable = false) private String name;
    private String hsn;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal price;
    @Column(precision = 12, scale = 2) private BigDecimal unitCostAtSale;
    @Column(nullable = false) private int qty;
    @Column(nullable = false) private int gstPercent;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal gross;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal discount;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal taxable;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal tax;

    protected OrderLine() {}
    public OrderLine(Product product, String sku, String name, String hsn, BigDecimal price, int qty,
                     int gstPercent, BigDecimal gross, BigDecimal discount, BigDecimal taxable, BigDecimal tax,
                     BigDecimal unitCostAtSale) {
        this.product = product; this.sku = sku; this.name = name; this.hsn = hsn; this.price = price;
        this.qty = qty; this.gstPercent = gstPercent; this.gross = gross; this.discount = discount;
        this.taxable = taxable; this.tax = tax; this.unitCostAtSale = unitCostAtSale;
    }
    void setOrder(SalesOrder order) { this.order = order; }
    public Product getProduct() { return product; }
    public String getSku() { return sku; }
    public String getName() { return name; }
    public String getHsn() { return hsn; }
    public BigDecimal getPrice() { return price; }
    public BigDecimal getUnitCostAtSale() { return unitCostAtSale; }
    public int getQty() { return qty; }
    public int getGstPercent() { return gstPercent; }
    public BigDecimal getGross() { return gross; }
    public BigDecimal getDiscount() { return discount; }
    public BigDecimal getTaxable() { return taxable; }
    public BigDecimal getTax() { return tax; }
}
