package com.shopledger.service;

import org.springframework.stereotype.Service;

@Service
public class TaxService {
    private final TaxProperties properties;
    public TaxService(TaxProperties properties) { this.properties = properties; }
    public int rateForHsn(String hsn) {
        if (hsn == null) return properties.getDefaultRate();
        return properties.getSlabs().getOrDefault(hsn, properties.getDefaultRate());
    }
}
