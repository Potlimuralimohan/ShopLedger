package com.shopledger.service;

import org.springframework.boot.context.properties.ConfigurationProperties;
import java.util.HashMap;
import java.util.Map;

@ConfigurationProperties(prefix = "shopledger.tax")
public class TaxProperties {
    private int defaultRate = 18;
    private Map<String, Integer> slabs = new HashMap<>();

    public int getDefaultRate() { return defaultRate; }
    public void setDefaultRate(int defaultRate) { this.defaultRate = defaultRate; }
    public Map<String, Integer> getSlabs() { return slabs; }
    public void setSlabs(Map<String, Integer> slabs) { this.slabs = slabs; }
}
