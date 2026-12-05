package com.insightwheels.job;

import java.time.Instant;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.insightwheels.entity.ops.JobLog;
import com.insightwheels.entity.ops.JobStatus;
import com.insightwheels.repository.ops.AuditLogRepository;
import com.insightwheels.repository.ops.ErrorCodeRepository;
import com.insightwheels.repository.ops.JobLogRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Ogni notte sposta in ops.audit_log_history le righe di audit più vecchie di un anno.
 *
 * Il lavoro vero lo fa la procedura ops.archive_audit_log(), che scrive da sola
 * la riga OK o KO in ops.job_log. Questo job si occupa solo del caso in cui la
 * procedura non riesce nemmeno a partire (es. procedura mancante, errore di connessione):
 * in quel caso la riga KO la scrive il backend.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuditArchiveJob {

    static final String JOB_NAME = "archive_audit_log";

    private final AuditLogRepository auditLogRepository;
    private final JobLogRepository jobLogRepository;
    private final ErrorCodeRepository errorCodeRepository;

    // Alle 02:00 ora italiana. L'orario si può cambiare da application.properties
    // (dopo i ":" c'è il valore di default).
    // Formato cron di Spring: secondi minuti ore giorno-del-mese mese giorno-della-settimana
    @Scheduled(cron = "${insightwheels.jobs.audit-archive.cron:0 0 2 * * *}", zone = "Europe/Rome")
    public void run() {
        log.info("Job {}: avvio", JOB_NAME);
        Instant startedAt = Instant.now();
        try {
            auditLogRepository.archiveOldRows();
            log.info("Job {}: terminato (esito in ops.job_log)", JOB_NAME);
        } catch (Exception e) {
            log.error("Job {}: la procedura non è partita", JOB_NAME, e);
            saveKo(startedAt, e);
        }
    }

    private void saveKo(Instant startedAt, Exception e) {
        try {
            JobLog ko = new JobLog();
            ko.setJobName(JOB_NAME);
            ko.setStartedAt(startedAt);
            ko.setEndedAt(Instant.now());
            ko.setStatus(JobStatus.KO);
            // getReferenceById non fa una SELECT: crea solo un "segnaposto" con l'id,
            // che basta a Hibernate per scrivere la chiave esterna.
            ko.setErrorCode(errorCodeRepository.getReferenceById("UNEXPECTED_ERROR"));
            ko.setDetails(e.getMessage());
            ko.setRowsProcessed(0);
            jobLogRepository.save(ko);
        } catch (Exception again) {
            // Se il DB è proprio irraggiungibile non si può scrivere nemmeno il KO:
            // resta solo il log del backend.
            log.error("Job {}: impossibile scrivere il KO in job_log", JOB_NAME, again);
        }
    }
}
