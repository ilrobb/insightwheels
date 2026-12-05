package com.insightwheels.repository.ops;

import org.springframework.data.jpa.repository.JpaRepository;
import com.insightwheels.entity.ops.AuditLogHistory;

// Sola lettura: l'entity è @Immutable, la riempie la procedura.
public interface AuditLogHistoryRepository extends JpaRepository<AuditLogHistory, Long> {
}
