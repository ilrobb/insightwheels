package com.insightwheels.entity.ops;

import java.time.Instant;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Una riga per ogni esecuzione di un job (procedure sul DB e job del backend).
 * Regola del DB (ck_job_log_error): OK -> errorCode null, KO -> errorCode obbligatorio.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "job_log", schema = "ops")
public class JobLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "job_name", length = 100, nullable = false)
    private String jobName;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 10, nullable = false)
    private JobStatus status;

    // Collegamento al dizionario: null se l'esecuzione è andata bene.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "error_code")
    private ErrorCode errorCode;

    @Column(name = "details", columnDefinition = "TEXT")
    private String details;

    @Column(name = "rows_processed")
    private Integer rowsProcessed;

    // Quando è partita l'email agli admin. Null = KO ancora da notificare.
    @Column(name = "notified_at")
    private Instant notifiedAt;
}
