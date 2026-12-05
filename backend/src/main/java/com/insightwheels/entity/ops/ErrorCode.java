package com.insightwheels.entity.ops;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Dizionario degli errori. Le righe si inseriscono SOLO con le migrazioni Flyway,
 * quindi per il backend è di sola lettura: @Immutable fa ignorare a Hibernate
 * qualsiasi modifica, e non servono i setter.
 */
@Entity
@Immutable
@Getter
@NoArgsConstructor
@Table(name = "error_code", schema = "ops")
public class ErrorCode {

    // Chiave "naturale": è il codice stesso (es. SYNC_RATE_LIMIT), niente @GeneratedValue.
    @Id
    @Column(name = "code", length = 50)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", length = 10, nullable = false)
    private Severity severity;

    @Column(name = "message", length = 500, nullable = false)
    private String message;

    @Column(name = "hint", length = 500)
    private String hint;
}
