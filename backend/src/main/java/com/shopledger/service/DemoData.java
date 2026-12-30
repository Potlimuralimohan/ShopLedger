package com.shopledger.service;

import com.shopledger.domain.Customer;
import com.shopledger.domain.Product;
import com.shopledger.repo.CustomerRepository;
import com.shopledger.repo.ProductRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.math.BigDecimal;
import java.util.List;

@Configuration
@ConditionalOnProperty(name = "shopledger.demo-data.enabled", havingValue = "true", matchIfMissing = true)
public class DemoData {
    @Bean
    ApplicationRunner seedDemoData(ProductRepository products, CustomerRepository customers) {
        return args -> {
            if (products.count() == 0) {
                products.saveAll(List.of(
                    p("GRN-001", "Indrayani Basmati Rice 5kg", "Staples & Grains", "bag", "1006", "640", 18, 2, 10),
                    p("GRN-002", "Unpolished Toor Dal 1kg", "Staples & Grains", "pkt", "0713", "165", 28, 0, 15),
                    p("GRN-003", "Kolhapuri Thick Poha 500g", "Staples & Grains", "pkt", "1104", "48", 35, 0, 20),
                    p("OIL-001", "Cold-Pressed Sunflower Oil 1L", "Oils & Spices", "btl", "1512", "190", 22, 4, 12),
                    p("OIL-002", "Cold-Pressed Groundnut Oil 5L", "Oils & Spices", "jar", "1508", "1120", 9, 1, 8),
                    p("DRY-001", "A2 Gir Cow Ghee 500ml", "Dairy & Ghee", "jar", "0405", "450", 1, 0, 5),
                    p("DRY-002", "Pasteurized Table Butter 500g", "Dairy & Ghee", "box", "0405", "260", 24, 0, 10),
                    p("BEV-001", "Assam CTC Masala Chai 250g", "Beverages & Packaged", "pkt", "0902", "140", 42, 0, 15),
                    p("BEV-002", "Filter Coffee Decoction Blend 500g", "Beverages & Packaged", "pkt", "0901", "310", 15, 0, 8),
                    p("GRN-004", "Organic Kolhapuri Jaggery 1kg", "Staples & Grains", "block", "1701", "85", 0, 0, 15),
                    p("SPC-001", "Byadgi Kashmiri Chilli Powder 500g", "Oils & Spices", "pkt", "0904", "220", 4, 3, 10),
                    p("BEV-003", "Kokum Sherbet Concentrate 750ml", "Beverages & Packaged", "btl", "2106", "180", 14, 0, 6)
                ));
            }
            if (customers.count() == 0) {
                customers.saveAll(List.of(
                    c("Meera Joshi", "98230 11420", "Retail", "", "5000", "450", "1982.01", "1200"),
                    c("Anil Kulkarni", "98901 44210", "Retail", "", "4000", "320", "0", "200"),
                    c("Priya Nair", "97654 88312", "Retail", "", "5000", "0", "0", "0"),
                    c("Suresh Deshmukh", "94220 77819", "Wholesale", "27AAJFD4412N1Z2", "15000", "1200", "1407", "1000"),
                    c("Kalyani Foods (Wholesale)", "020 2445 9921", "Wholesale", "27AABCK8821M1Z9", "25000", "2500", "2194.50", "2500")
                ));
            }
        };
    }
    private Product p(String sku, String name, String category, String unit, String hsn, String price,
                      int stock, int reserved, int reorder) {
        return new Product(sku, name, category, unit, hsn, new BigDecimal(price), stock, reserved, reorder);
    }
    private Customer c(String name, String phone, String type, String gstin, String limit,
                       String opening, String billed, String settled) {
        return new Customer(name, phone, type, gstin, new BigDecimal(limit), new BigDecimal(opening),
            new BigDecimal(billed), new BigDecimal(settled));
    }
}
