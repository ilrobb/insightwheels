package com.insightwheels.repository.ops;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import com.insightwheels.entity.ops.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    // Lancia la procedura PL/pgSQL di archiviazione (job delle 02:00).
    // nativeQuery = SQL vero di PostgreSQL, non JPQL. @Modifying perché non è una SELECT.
    // @Transactional: le query che modificano i dati devono girare in una transazione.
    // Sta QUI e non sul job, così se la CALL fallisce il job può ancora salvare
    // la riga KO in una transazione nuova e pulita.
    @Transactional
    @Modifying
    @Query(value = "CALL ops.archive_audit_log()", nativeQuery = true)
    void archiveOldRows();
}
