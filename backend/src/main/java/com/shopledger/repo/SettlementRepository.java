package com.shopledger.repo;

import com.shopledger.domain.Settlement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Sort;

public interface SettlementRepository extends JpaRepository<Settlement, Long> {
    default java.util.List<Settlement> newestFirst() {
        return findAll(Sort.by(Sort.Direction.DESC, "date", "id"));
    }
}
