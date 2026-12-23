package com.shopledger.repo;

import com.shopledger.domain.SalesOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Sort;

public interface SalesOrderRepository extends JpaRepository<SalesOrder, Long> {
    default java.util.List<SalesOrder> newestFirst() {
        return findAll(Sort.by(Sort.Direction.DESC, "date", "id"));
    }
}
