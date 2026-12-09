package com.insightwheels.job;

import com.insightwheels.client.racehooks.sync.RaceHooksSyncService;
import com.insightwheels.entity.ops.JobLog;
import com.insightwheels.entity.ops.JobStatus;

import com.insightwheels.repository.ops.ErrorCodeRepository;
import com.insightwheels.repository.ops.JobLogRepository;

import java.time.Instant;
import java.time.Year;
import java.time.ZoneId;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;


@Slf4j
@Component
@RequiredArgsConstructor
public class RaceHooksSyncJob {

    static final String JOB_NAME = "racehooks_sync";

    private final RaceHooksSyncService raceHooksSyncService;
    private final ErrorCodeRepository errorCodeRepository;
    private final JobLogRepository jobLogRepository;

    @Scheduled(cron = "${insightwheels.jobs.racehooks-sync.cron:0 0 6 * * MON}", zone = "Europe/Rome")
    public void run() {
        log.info("Job {}: avvio", JOB_NAME);
        Instant startedAt = Instant.now();
        int season = Year.now(ZoneId.of("Europe/Rome")).getValue();
        try {
            int races = raceHooksSyncService.syncSeason(season);
            saveOk(startedAt, races, "Calendario " + season + ": " + races + " gare");
            log.info("Job {}: terminato, {} gare", JOB_NAME, races);
        } catch (HttpClientErrorException.TooManyRequests e) {
            log.warn("Job {}: troppe richieste a RaceHooks", JOB_NAME, e);
            saveKo(startedAt, "SYNC_RATE_LIMIT", e);
        } catch (RestClientException e) {
            log.error("Job {}: RaceHooks non risponde", JOB_NAME, e);
            saveKo(startedAt, "SYNC_API_UNAVAILABLE", e);
        } catch (Exception e) {
            log.error("Job {}: errore", JOB_NAME, e);
            saveKo(startedAt, "UNEXPECTED_ERROR", e);
        }
    }

    private void saveKo(Instant startedAt, String errorCode, Exception e) {
        try {
            JobLog ko = new JobLog();
            ko.setJobName(JOB_NAME);
            ko.setStartedAt(startedAt);
            ko.setEndedAt(Instant.now());
            ko.setStatus(JobStatus.KO);
            // getReferenceById non fa una SELECT: crea solo un "segnaposto" con l'id,
            // che basta a Hibernate per scrivere la chiave esterna.
            ko.setErrorCode(errorCodeRepository.getReferenceById(errorCode));
            ko.setDetails(e.getMessage());
            ko.setRowsProcessed(0);
            jobLogRepository.save(ko);
        } catch (Exception again) {
            // Se il DB è proprio irraggiungibile non si può scrivere nemmeno il KO:
            // resta solo il log del backend.
            log.error("Job {}: impossibile scrivere il KO in job_log", JOB_NAME, again);
        }
    }

        private void saveOk(Instant startedAt, int races, String message) {
        try {
            JobLog ok = new JobLog();
            ok.setJobName(JOB_NAME);
            ok.setStartedAt(startedAt);
            ok.setEndedAt(Instant.now());
            ok.setStatus(JobStatus.OK);
            ok.setDetails(message);
            ok.setRowsProcessed(races);
            jobLogRepository.save(ok);
        } catch (Exception again) {
            // Se il DB è proprio irraggiungibile non si può scrivere nemmeno il KO:
            // resta solo il log del backend.
            log.error("Job {}: impossibile scrivere la riga OK in job_log", JOB_NAME, again);
        }
    }
}
