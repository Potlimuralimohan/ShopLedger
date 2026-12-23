package com.shopledger.service;

import com.shopledger.api.ApiDtos.*;
import com.shopledger.domain.*;
import com.shopledger.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class ReportService {
    private final SalesOrderRepository orders;
    private final CustomerRepository customers;
    private final ProductRepository products;
    public ReportService(SalesOrderRepository orders, CustomerRepository customers, ProductRepository products) {
        this.orders = orders; this.customers = customers; this.products = products;
    }
    @Transactional(readOnly = true)
    public DashboardView dashboard() {
        List<SalesOrder> all = orders.findAll();
        List<SalesOrder> active = all.stream().filter(o -> !o.getStatus().equalsIgnoreCase("cancelled")).toList();
        BigDecimal revenue = sum(active, SalesOrder::getTotal);
        BigDecimal tax = sum(active, SalesOrder::getTax);
        BigDecimal discount = sum(active, SalesOrder::getDiscount);
        BigDecimal receivable = customers.findAll().stream().map(Customer::getBalance).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<Product> stock = products.findAll();
        int out = (int) stock.stream().filter(p -> p.getSellable() == 0).count();
        int low = (int) stock.stream().filter(p -> p.getSellable() > 0 && p.getSellable() <= p.getReorderLevel()).count();
        int mismatch = (int) reconciliation().stream().filter(row -> !row.matched()).count();
        return new DashboardView(revenue, tax, discount, all.size(), active.size(),
            all.stream().filter(o -> o.getStatus().equalsIgnoreCase("pending")).count(),
            all.stream().filter(o -> o.getStatus().equalsIgnoreCase("cancelled")).count(), receivable,
            stock.size(), out, low, mismatch);
    }
    @Transactional(readOnly = true)
    public ReconciliationView reconciliationView() {
        List<ReconciliationRow> rows = reconciliation();
        return new ReconciliationView(rows.size(), (int) rows.stream().filter(row -> !row.matched()).count(), rows);
    }
    private List<ReconciliationRow> reconciliation() {
        return orders.newestFirst().stream().filter(o -> !o.getStatus().equalsIgnoreCase("cancelled")).map(o -> {
            BigDecimal lineTax = o.getItems().stream().map(OrderLine::getTax).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = o.getItems().stream().map(item -> item.getTaxable().add(item.getTax())).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
            boolean matched = lineTax.compareTo(o.getTax()) == 0 && lineTotal.compareTo(o.getTotal()) == 0;
            return new ReconciliationRow(o.getId(), o.getDate(), o.getCustomerName(), o.getTax(), lineTax,
                o.getTotal(), lineTotal, matched);
        }).toList();
    }
    private BigDecimal sum(List<SalesOrder> list, java.util.function.Function<SalesOrder, BigDecimal> field) {
        return list.stream().map(field).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
    }
}
