package com.insightwheels.entity.ops;

import java.time.Instant;

import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Archivio dell'audit più vecchio di un anno. Lo riempie SOLO la procedura
 * ops.archive_audit_log(): il backend lo legge e basta (@Immutable, niente setter).
 */
@Entity
@Immutable
@Getter
@NoArgsConstructor
@Table(name = "audit_log_history", schema = "ops")
public class AuditLogHistory {

    // Niente @GeneratedValue: conserva l'id originale della riga di audit_log.
    @Id
    private Long id;

    // Solo l'id, senza @ManyToOne: nel DB non c'è la chiave esterna,
    // perché l'utente potrebbe non esistere più.
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "user_email", length = 255)
    private String userEmail;

    @Column(name = "action", length = 50, nullable = false)
    private String action;

    @Column(name = "entity_type", length = 50)
    private String entityType;

    @Column(name = "entity_id")
    private Long entityId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "details", columnDefinition = "jsonb")
    private String details;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "archived_at", nullable = false)
    private Instant archivedAt;
}
