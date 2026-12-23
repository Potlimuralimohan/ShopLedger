package com.shopledger.service;

import com.shopledger.api.ApiDtos.*;
import com.shopledger.domain.*;
import com.shopledger.repo.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Service
public class InventoryService {
    private final ProductRepository products;
    private final StockMovementRepository movements;
    private final SalesOrderRepository orders;
    public InventoryService(ProductRepository products, StockMovementRepository movements, SalesOrderRepository orders) {
        this.products = products; this.movements = movements; this.orders = orders;
    }

    @Transactional
    public StockMovementView receive(Long productId, RestockRequest request) {
        Product product = products.findByIdForUpdate(productId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        try { product.receiveStock(request.quantity(), request.unitCost(), request.openingUnitCost()); }
        catch (IllegalArgumentException error) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, error.getMessage()); }
        StockMovement movement = movements.save(new StockMovement(product, "STOCK_IN", request.quantity(), product.getStock(), request.unitCost(), null));
        return view(movement);
    }

    @Transactional(readOnly = true)
    public DailyStockView daily(LocalDate date) {
        LocalDate day = date == null ? LocalDate.now() : date;
        List<StockMovementView> rows = movements.findByOccurredAtGreaterThanEqualAndOccurredAtLessThanOrderByOccurredAtDesc(
            day.atStartOfDay(), day.plusDays(1).atStartOfDay()).stream().map(this::view).toList();
        return new DailyStockView(day, rows);
    }

    @Transactional(readOnly = true)
    public ProfitReportView profit(LocalDate from, LocalDate to) {
        LocalDate start = from == null ? LocalDate.MIN : from;
        LocalDate end = to == null ? LocalDate.MAX : to;
        Map<Long, ProfitAccumulator> totals = new LinkedHashMap<>();
        orders.newestFirst().stream().filter(o -> !o.getStatus().equalsIgnoreCase("cancelled"))
            .filter(o -> !o.getDate().isBefore(start) && !o.getDate().isAfter(end)).forEach(order ->
                order.getItems().forEach(line -> {
                    Long id = line.getProduct().getId();
                    ProfitAccumulator row = totals.computeIfAbsent(id, ignored -> new ProfitAccumulator(
                        id, line.getSku(), line.getName()));
                    row.units += line.getQty();
                    row.sales = row.sales.add(line.getTaxable());
                    if (line.getUnitCostAtSale() == null) row.unitsWithoutCost += line.getQty();
                    else row.cost = row.cost.add(line.getUnitCostAtSale().multiply(BigDecimal.valueOf(line.getQty())));
                }));
        List<ProductProfitView> rows = totals.values().stream().map(p -> new ProductProfitView(p.id, p.sku, p.name,
            p.units, p.sales, p.unitsWithoutCost == 0 ? p.cost : null,
            p.unitsWithoutCost == 0 ? p.sales.subtract(p.cost) : null, p.unitsWithoutCost)).toList();
        return new ProfitReportView(from, to, rows);
    }

    private StockMovementView view(StockMovement movement) {
        Product p = movement.getProduct();
        return new StockMovementView(movement.getId(), p.getSku(), p.getName(), movement.getType(), movement.getQuantity(),
            movement.getStockAfter(), movement.getUnitCost(), movement.getOrderId(), movement.getOccurredAt());
    }
    private static final class ProfitAccumulator {
        final Long id; final String sku, name; int units, unitsWithoutCost;
        BigDecimal sales = BigDecimal.ZERO, cost = BigDecimal.ZERO;
        ProfitAccumulator(Long id, String sku, String name) { this.id = id; this.sku = sku; this.name = name; }
    }
}
