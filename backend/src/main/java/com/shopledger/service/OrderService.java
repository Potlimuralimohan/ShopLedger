package com.shopledger.service;

import com.shopledger.api.ApiDtos.*;
import com.shopledger.domain.*;
import com.shopledger.repo.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service
public class OrderService {
    private final ProductRepository products;
    private final CustomerRepository customers;
    private final SalesOrderRepository orders;
    private final PricingService pricing;
    private final StockMovementRepository movements;

    public OrderService(ProductRepository products, CustomerRepository customers,
                        SalesOrderRepository orders, PricingService pricing, StockMovementRepository movements) {
        this.products = products; this.customers = customers; this.orders = orders; this.pricing = pricing; this.movements = movements;
    }

    @Transactional
    public OrderView place(PlaceOrderRequest request) {
        LinkedHashMap<Long, Integer> quantities = new LinkedHashMap<>();
        for (CartItem item : request.items()) quantities.merge(item.productId(), item.qty(), Integer::sum);
        List<PricingService.PricedItem> resolved = new ArrayList<>();
        for (var entry : quantities.entrySet()) {
            Product product = products.findByIdForUpdate(entry.getKey())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown product ID " + entry.getKey()));
            if (entry.getValue() > product.getSellable()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    product.getName() + " has only " + product.getSellable() + " sellable units available");
            }
            resolved.add(new PricingService.PricedItem(product, entry.getValue(), null));
        }
        PricingService.Calculation calculation = pricing.calculateResolved(resolved, request.coupon());
        String couponError = pricing.validateCoupon(request.coupon(), calculation.totals().subtotal());
        if (couponError != null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, couponError);

        String paymentMode = request.paymentMode() == null || request.paymentMode().isBlank()
            ? "cash" : request.paymentMode().trim().toLowerCase(Locale.ROOT);
        String status = request.status() == null || request.status().isBlank()
            ? "completed" : request.status().trim().toLowerCase(Locale.ROOT);
        if (!Set.of("completed", "pending").contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status must be completed or pending");
        }

        Customer customer = null;
        if (request.customerId() != null) {
            customer = customers.findById(request.customerId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Customer account not found"));
        }
        if (paymentMode.equals("khata")) {
            if (customer == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select a registered Khata customer account");
            BigDecimal projected = customer.getBalance().add(calculation.totals().total());
            if (customer.getCreditLimit().signum() > 0 && projected.compareTo(customer.getCreditLimit()) > 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Khata credit limit exceeded for " + customer.getName());
            }
            customer.bill(calculation.totals().total());
        }

        String customerName = customer != null ? customer.getName()
            : request.customer() == null || request.customer().isBlank() ? "Walk-in" : request.customer().trim();
        Totals totals = calculation.totals();
        SalesOrder order = new SalesOrder(customerName, paymentMode, status,
            request.coupon() == null ? "" : request.coupon().trim().toUpperCase(Locale.ROOT), customer,
            totals.subtotal(), totals.discount(), totals.tax(), totals.total());
        for (PricingService.PricedItem item : calculation.items()) {
            Product product = item.product();
            product.removeStock(item.qty());
            PriceLine line = item.line();
            order.addItem(new OrderLine(product, product.getSku(), product.getName(), product.getHsn(),
                product.getPrice(), item.qty(), line.gstPercent(), line.gross(), line.discount(), line.taxable(), line.tax(), product.getAverageCost()));
        }
        SalesOrder saved = orders.save(order);
        for (PricingService.PricedItem item : calculation.items()) {
            Product product = item.product();
            movements.save(new StockMovement(product, "SALE", item.qty(), product.getStock(), product.getAverageCost(), saved.getId()));
        }
        return view(saved);
    }

    @Transactional(readOnly = true)
    public List<OrderView> list(String status, String search, String from, String to) {
        LocalDate fromDate = parseDate(from);
        LocalDate toDate = parseDate(to);
        String query = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        return orders.newestFirst().stream()
            .filter(o -> status == null || status.isBlank() || status.equalsIgnoreCase("all") || o.getStatus().equalsIgnoreCase(status))
            .filter(o -> query.isEmpty() || String.valueOf(o.getId()).contains(query)
                || o.getCustomerName().toLowerCase(Locale.ROOT).contains(query)
                || (o.getCoupon() != null && o.getCoupon().toLowerCase(Locale.ROOT).contains(query)))
            .filter(o -> fromDate == null || !o.getDate().isBefore(fromDate))
            .filter(o -> toDate == null || !o.getDate().isAfter(toDate))
            .map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public OrderView get(Long id) { return view(find(id)); }

    @Transactional
    public OrderView cancel(Long id, String reason) {
        SalesOrder order = find(id);
        if (order.getStatus().equalsIgnoreCase("cancelled")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order #" + id + " is already cancelled");
        }
        for (OrderLine line : order.getItems()) {
            line.getProduct().restoreStock(line.getQty());
            movements.save(new StockMovement(line.getProduct(), "CANCEL_RESTOCK", line.getQty(),
                line.getProduct().getStock(), line.getUnitCostAtSale(), order.getId()));
        }
        if (order.getCustomer() != null && order.getPaymentMode().equalsIgnoreCase("khata")) {
            order.getCustomer().reverseBill(order.getTotal());
        }
        order.cancel();
        return view(order);
    }

    @Transactional(readOnly = true)
    public PreviewView preview(PreviewRequest request) {
        PricingService.Calculation calculation = pricing.calculate(request.items(), request.coupon());
        String error = pricing.validateCoupon(request.coupon(), calculation.totals().subtotal());
        Totals totals = error == null ? calculation.totals()
            : pricing.calculate(request.items(), "").totals();
        return new PreviewView(totals, error == null, error);
    }

    private SalesOrder find(Long id) {
        return orders.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
    }
    private LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) return null;
        try { return LocalDate.parse(value); }
        catch (DateTimeParseException error) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dates must use YYYY-MM-DD"); }
    }
    private OrderView view(SalesOrder order) {
        BigDecimal cgst = order.getTax().divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
        BigDecimal sgst = order.getTax().subtract(cgst).setScale(2, RoundingMode.HALF_UP);
        List<OrderLineView> lines = order.getItems().stream().map(line -> new OrderLineView(
            line.getProduct().getId(), line.getSku(), line.getName(), line.getHsn(), line.getQty(), line.getPrice(),
            line.getGstPercent(), line.getGross(), line.getDiscount(), line.getTaxable(), line.getTax())).toList();
        return new OrderView(order.getId(), order.getDate(), order.getCustomerName(),
            order.getCustomer() == null ? null : order.getCustomer().getId(), order.getPaymentMode(), order.getStatus(),
            order.getCoupon(), order.getSubtotal(), order.getDiscount(), order.getTax(), cgst, sgst, order.getTotal(), lines);
    }
}
