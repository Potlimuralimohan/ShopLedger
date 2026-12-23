package com.shopledger.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "sales_orders")
public class SalesOrder {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false) private LocalDate date = LocalDate.now();
    @Column(nullable = false) private String customerName = "Walk-in";
    private String paymentMode = "cash";
    private String status = "completed";
    private String coupon = "";
    @ManyToOne(fetch = FetchType.LAZY) private Customer customer;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal subtotal = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal discount = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal tax = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal total = BigDecimal.ZERO;
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderLine> items = new ArrayList<>();

    protected SalesOrder() {}
    public SalesOrder(String customerName, String paymentMode, String status, String coupon, Customer customer,
                      BigDecimal subtotal, BigDecimal discount, BigDecimal tax, BigDecimal total) {
        this.customerName = customerName; this.paymentMode = paymentMode; this.status = status;
        this.coupon = coupon; this.customer = customer; this.subtotal = subtotal;
        this.discount = discount; this.tax = tax; this.total = total;
    }
    public void addItem(OrderLine item) { items.add(item); item.setOrder(this); }
    public void cancel() { status = "cancelled"; }
    public Long getId() { return id; }
    public LocalDate getDate() { return date; }
    public String getCustomerName() { return customerName; }
    public String getPaymentMode() { return paymentMode; }
    public String getStatus() { return status; }
    public String getCoupon() { return coupon; }
    public Customer getCustomer() { return customer; }
    public BigDecimal getSubtotal() { return subtotal; }
    public BigDecimal getDiscount() { return discount; }
    public BigDecimal getTax() { return tax; }
    public BigDecimal getTotal() { return total; }
    public List<OrderLine> getItems() { return items; }
}
