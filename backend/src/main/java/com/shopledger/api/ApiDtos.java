package com.shopledger.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class ApiDtos {
    private ApiDtos() {}

    public record CartItem(@NotNull Long productId, @NotNull @Min(1) Integer qty) {}
    public record PlaceOrderRequest(@NotEmpty List<@Valid CartItem> items, Long customerId,
                                    String customer, String paymentMode, String status, String coupon) {}
    public record PreviewRequest(@NotEmpty List<@Valid CartItem> items, String coupon) {}
    public record SettlementRequest(@NotNull @DecimalMin(value = "0.01") BigDecimal amount,
                                    String mode, String note) {}
    public record RestockRequest(@NotNull @Min(1) Integer quantity,
                                 @NotNull @DecimalMin("0.00") BigDecimal unitCost,
                                 @DecimalMin("0.00") BigDecimal openingUnitCost) {}
    public record ProductView(Long id, String sku, String name, String category, String unit, String hsn,
                              int gstPercent, BigDecimal price, int stock, int reserved,
                              int sellable, int reorderLevel, BigDecimal averageCost) {}
    public record CustomerView(Long id, String name, String phone, String type, String gstin,
                               BigDecimal creditLimit, BigDecimal openingBalance,
                               BigDecimal totalBilled, BigDecimal totalSettled, BigDecimal balance) {}
    public record SettlementView(Long id, Long customerId, String customerName, LocalDate date,
                                 BigDecimal amount, String mode, String note) {}
    public record SettlementResult(CustomerView customer, SettlementView settlement) {}
    public record OrderLineView(Long productId, String sku, String name, String hsn, int qty,
                                BigDecimal price, int gstPercent, BigDecimal gross,
                                BigDecimal discount, BigDecimal taxable, BigDecimal tax) {}
    public record OrderView(Long id, LocalDate date, String customer, Long customerId,
                            String paymentMode, String status, String coupon, BigDecimal subtotal,
                            BigDecimal discount, BigDecimal tax, BigDecimal cgst, BigDecimal sgst,
                            BigDecimal total, List<OrderLineView> items) {}
    public record PriceLine(Long productId, String name, String hsn, int qty, int gstPercent,
                            BigDecimal gross, BigDecimal discount, BigDecimal taxable,
                            BigDecimal tax, BigDecimal net) {}
    public record Totals(BigDecimal subtotal, BigDecimal discount, BigDecimal taxable,
                         BigDecimal tax, BigDecimal cgst, BigDecimal sgst, BigDecimal total,
                         List<PriceLine> lines) {}
    public record CouponView(String code, String type, int value, BigDecimal minOrder,
                             BigDecimal maxDiscount, String description) {}
    public record PreviewView(Totals totals, boolean couponValid, String couponError) {}
    public record DashboardView(BigDecimal grossRevenue, BigDecimal totalTaxCollected,
                                BigDecimal totalDiscountGiven, long totalOrders, long activeOrders,
                                long pendingOrders, long cancelledOrders, BigDecimal khataReceivable,
                                int totalSkus, int outOfStock, int lowStock, int reconciliationMismatches) {}
    public record ReconciliationRow(Long orderId, LocalDate date, String customer,
                                    BigDecimal ledgerTax, BigDecimal invoiceTax,
                                    BigDecimal ledgerTotal, BigDecimal invoiceTotal, boolean matched) {}
    public record ReconciliationView(int totalChecked, int mismatchCount,
                                     List<ReconciliationRow> rows) {}
    public record StockMovementView(Long id, String sku, String product, String type, int quantity,
                                    int stockAfter, BigDecimal unitCost, Long orderId, java.time.LocalDateTime date) {}
    public record DailyStockView(java.time.LocalDate date, List<StockMovementView> movements) {}
    public record ProductProfitView(Long productId, String sku, String product, int unitsSold,
                                    BigDecimal salesBeforeTax, BigDecimal costOfGoods, BigDecimal grossProfit,
                                    int unitsWithoutCost) {}
    public record ProfitReportView(java.time.LocalDate from, java.time.LocalDate to,
                                   List<ProductProfitView> products) {}
    public record MessageView(String message) {}
}
