package com.shopledger.api;

import com.shopledger.api.ApiDtos.DashboardView;
import com.shopledger.api.ApiDtos.ReconciliationView;
import com.shopledger.service.ReportService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
    private final ReportService reports;
    public ReportController(ReportService reports) { this.reports = reports; }
    @GetMapping("/dashboard") public DashboardView dashboard() { return reports.dashboard(); }
    @GetMapping("/gst-reconciliation") public ReconciliationView reconciliation() { return reports.reconciliationView(); }
}
