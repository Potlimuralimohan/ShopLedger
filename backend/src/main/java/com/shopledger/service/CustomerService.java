package com.shopledger.service;

import com.shopledger.api.ApiDtos.*;
import com.shopledger.domain.Customer;
import com.shopledger.domain.Settlement;
import com.shopledger.repo.CustomerRepository;
import com.shopledger.repo.SettlementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.math.BigDecimal;
import java.util.List;

@Service
public class CustomerService {
    private final CustomerRepository customers;
    private final SettlementRepository settlements;
    public CustomerService(CustomerRepository customers, SettlementRepository settlements) {
        this.customers = customers; this.settlements = settlements;
    }
    @Transactional(readOnly = true)
    public List<CustomerView> customers() { return customers.findAll().stream().map(this::view).toList(); }
    @Transactional(readOnly = true)
    public List<SettlementView> settlements() {
        return settlements.newestFirst().stream().limit(25).map(this::settlementView).toList();
    }
    @Transactional
    public SettlementResult settle(Long id, SettlementRequest request) {
        Customer customer = customers.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found"));
        BigDecimal amount = request.amount().setScale(2, java.math.RoundingMode.HALF_UP);
        customer.settle(amount);
        Settlement settlement = settlements.save(new Settlement(customer, amount,
            request.mode() == null || request.mode().isBlank() ? "upi" : request.mode(),
            request.note() == null ? "Khata settlement" : request.note()));
        return new SettlementResult(view(customer), settlementView(settlement));
    }
    private CustomerView view(Customer c) {
        return new CustomerView(c.getId(), c.getName(), c.getPhone(), c.getType(), c.getGstin(), c.getCreditLimit(),
            c.getOpeningBalance(), c.getTotalBilled(), c.getTotalSettled(), c.getBalance());
    }
    private SettlementView settlementView(Settlement s) {
        return new SettlementView(s.getId(), s.getCustomer().getId(), s.getCustomer().getName(), s.getDate(), s.getAmount(), s.getMode(), s.getNote());
    }
}
