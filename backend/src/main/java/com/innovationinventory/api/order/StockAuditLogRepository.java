package com.innovationinventory.api.order;

import org.springframework.data.jpa.repository.JpaRepository;

public interface StockAuditLogRepository extends JpaRepository<StockAuditLog, Long> {
}
