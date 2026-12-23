package com.shopledger.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "customers")
public class Customer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false) private String name;
    private String phone;
    private String type;
    private String gstin;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal creditLimit = new BigDecimal("5000.00");
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal openingBalance = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal totalBilled = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal totalSettled = BigDecimal.ZERO;

    protected Customer() {}

    public Customer(String name, String phone, String type, String gstin, BigDecimal creditLimit,
                    BigDecimal openingBalance, BigDecimal totalBilled, BigDecimal totalSettled) {
        this.name = name; this.phone = phone; this.type = type; this.gstin = gstin;
        this.creditLimit = creditLimit; this.openingBalance = openingBalance;
        this.totalBilled = totalBilled; this.totalSettled = totalSettled;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getType() { return type; }
    public String getGstin() { return gstin; }
    public BigDecimal getCreditLimit() { return creditLimit; }
    public BigDecimal getOpeningBalance() { return openingBalance; }
    public BigDecimal getTotalBilled() { return totalBilled; }
    public BigDecimal getTotalSettled() { return totalSettled; }
    public BigDecimal getBalance() { return openingBalance.add(totalBilled).subtract(totalSettled); }
    public void bill(BigDecimal amount) { totalBilled = totalBilled.add(amount); }
    public void reverseBill(BigDecimal amount) { totalBilled = totalBilled.subtract(amount).max(BigDecimal.ZERO); }
    public void settle(BigDecimal amount) { totalSettled = totalSettled.add(amount); }
}
