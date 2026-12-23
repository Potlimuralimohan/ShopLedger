package com.shopledger.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "settlements")
public class Settlement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) private Customer customer;
    @Column(nullable = false) private LocalDate date = LocalDate.now();
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal amount;
    private String mode;
    private String note;

    protected Settlement() {}
    public Settlement(Customer customer, BigDecimal amount, String mode, String note) {
        this.customer = customer; this.amount = amount; this.mode = mode; this.note = note;
    }
    public Long getId() { return id; }
    public Customer getCustomer() { return customer; }
    public LocalDate getDate() { return date; }
    public BigDecimal getAmount() { return amount; }
    public String getMode() { return mode; }
    public String getNote() { return note; }
}
