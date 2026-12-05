package com.insightwheels.entity.ops;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.insightwheels.entity.app.AppUser;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Chi ha fatto cosa: login (anche falliti) e creazioni/modifiche/cancellazioni. */
@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "audit_log", schema = "ops")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Null = azione del sistema o di un anonimo (es. login fallito).
    // Nel DB c'è ON DELETE SET NULL: se l'utente viene cancellato, la riga resta.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private AppUser user;

    // Copia dell'email: resta leggibile anche se l'utente non esiste più.
    @Column(name = "user_email", length = 255)
    private String userEmail;

    // Es. LOGIN, LOGIN_FAILED, ARTICLE_CREATED, USER_ROLE_CHANGED
    @Column(name = "action", length = 50, nullable = false)
    private String action;

    // Es. ARTICLE, COMMENT, APP_USER
    @Column(name = "entity_type", length = 50)
    private String entityType;

    @Column(name = "entity_id")
    private Long entityId;

    // JSONB: in Java è una String con del JSON dentro, es. {"from":"USER","to":"JOURNALIST"}.
    // @JdbcTypeCode(SqlTypes.JSON) dice a Hibernate di trattarla come JSON e non come testo.
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "details", columnDefinition = "jsonb")
    private String details;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
