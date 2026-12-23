package com.shopledger.service;

import com.shopledger.api.ApiDtos.CouponView;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class CouponService {
    public record Coupon(String code, String type, int value, BigDecimal minOrder,
                         BigDecimal maxDiscount, boolean active, String description) {}

    private final Map<String, Coupon> coupons = Map.of(
        "SAVE10", new Coupon("SAVE10", "percent", 10, new BigDecimal("500.00"), new BigDecimal("150.00"), true, "10% off, up to 150"),
        "FLAT50", new Coupon("FLAT50", "flat", 50, new BigDecimal("300.00"), new BigDecimal("50.00"), true, "Flat 50 off"),
        "WELCOME", new Coupon("WELCOME", "percent", 5, BigDecimal.ZERO, new BigDecimal("100.00"), true, "5% welcome discount"),
        "WHOLESALE15", new Coupon("WHOLESALE15", "percent", 15, new BigDecimal("2000.00"), new BigDecimal("400.00"), true, "15% off bulk orders"),
        "DIWALI20", new Coupon("DIWALI20", "percent", 20, new BigDecimal("1000.00"), new BigDecimal("250.00"), false, "Expired festive promo")
    );

    public String normalize(String code) { return code == null ? "" : code.trim().toUpperCase(Locale.ROOT); }
    public Coupon get(String code) {
        Coupon coupon = coupons.get(normalize(code));
        return coupon != null && coupon.active() ? coupon : null;
    }
    public String validate(String code, BigDecimal subtotal) {
        String clean = normalize(code);
        if (clean.isEmpty()) return null;
        Coupon coupon = coupons.get(clean);
        if (coupon == null) return "Invalid coupon code: " + clean;
        if (!coupon.active()) return "Coupon " + clean + " has expired";
        if (subtotal.compareTo(coupon.minOrder()) < 0) return "Coupon " + clean + " requires a minimum subtotal of " + coupon.minOrder();
        return null;
    }
    public BigDecimal discount(String code, BigDecimal subtotal) {
        Coupon coupon = get(code);
        if (coupon == null || subtotal.signum() <= 0 || subtotal.compareTo(coupon.minOrder()) < 0) return BigDecimal.ZERO;
        BigDecimal value = coupon.type().equals("percent")
            ? subtotal.multiply(BigDecimal.valueOf(coupon.value())).divide(BigDecimal.valueOf(100))
            : BigDecimal.valueOf(coupon.value());
        if (coupon.maxDiscount() != null) value = value.min(coupon.maxDiscount());
        return value.min(subtotal).setScale(2, java.math.RoundingMode.HALF_UP);
    }
    public List<CouponView> activeCoupons() {
        return coupons.values().stream().filter(Coupon::active)
            .map(c -> new CouponView(c.code(), c.type(), c.value(), c.minOrder(), c.maxDiscount(), c.description())).toList();
    }
}
