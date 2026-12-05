package com.insightwheels.job;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.insightwheels.entity.app.AppUser;
import com.insightwheels.entity.app.Role;
import com.insightwheels.entity.ops.ErrorCode;
import com.insightwheels.entity.ops.JobLog;
import com.insightwheels.entity.ops.JobStatus;
import com.insightwheels.repository.app.AppUserRepository;
import com.insightwheels.repository.ops.JobLogRepository;
import com.insightwheels.service.MailService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Ogni 15 minuti cerca in ops.job_log i KO non ancora notificati (notified_at NULL)
 * e manda UNA email riassuntiva a tutti gli ADMIN. Poi valorizza notified_at,
 * così la stessa riga non viene rimandata.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KoNotifierJob {

    private static final ZoneId ROME = ZoneId.of("Europe/Rome");
    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ROME);

    private final JobLogRepository jobLogRepository;
    private final AppUserRepository appUserRepository;
    private final MailService mailService;

    // @Transactional sul job, questa volta, per due motivi:
    //  1. errorCode è LAZY: per leggerne message e hint serve una sessione Hibernate aperta;
    //  2. se l'invio dell'email fallisce, l'eccezione annulla tutto: notified_at resta NULL
    //     e al giro successivo il job riprova.
    @Transactional
    @Scheduled(cron = "${insightwheels.jobs.ko-notifier.cron:0 */15 * * * *}", zone = "Europe/Rome")
    public void run() {
        List<JobLog> kos = jobLogRepository.findByStatusAndNotifiedAtIsNullOrderByStartedAtAsc(JobStatus.KO);
        if (kos.isEmpty()) {
            return;   // caso normale: niente da segnalare, nemmeno nel log
        }

        String[] admins = appUserRepository.findByRole(Role.ADMIN).stream()
                .map(AppUser::getEmail)
                .toArray(String[]::new);
        if (admins.length == 0) {
            // Non segno notified_at: appena esisterà un admin, riceverà anche questi KO.
            log.warn("{} KO da notificare, ma non c'è nessun utente ADMIN", kos.size());
            return;
        }

        String subject = "[InsightWheels] " + kos.size() + " job falliti";
        mailService.sendText(admins, subject, buildBody(kos));

        // Dirty checking: dentro una transazione basta cambiare il campo,
        // Hibernate fa l'UPDATE da solo al commit (niente save()).
        Instant now = Instant.now();
        kos.forEach(ko -> ko.setNotifiedAt(now));

        log.info("Notificati {} KO a {} admin", kos.size(), admins.length);
    }

    private String buildBody(List<JobLog> kos) {
        StringBuilder sb = new StringBuilder("Ciao,\nalcuni job di InsightWheels sono falliti:\n");
        for (JobLog ko : kos) {
            ErrorCode error = ko.getErrorCode();
            sb.append("\n----------------------------------------\n")
              .append("Job:      ").append(ko.getJobName()).append('\n')
              .append("Quando:   ").append(FORMAT.format(ko.getStartedAt())).append('\n')
              .append("Errore:   ").append(error.getCode())
              .append(" (").append(error.getSeverity()).append(")\n")
              .append("Cosa:     ").append(error.getMessage()).append('\n');
            if (error.getHint() != null) {
                sb.append("Cosa fare: ").append(error.getHint()).append('\n');
            }
            if (ko.getDetails() != null) {
                sb.append("Dettagli: ").append(ko.getDetails()).append('\n');
            }
        }
        sb.append("\n----------------------------------------\n")
          .append("Il dettaglio completo è nella tabella ops.job_log.\n");
        return sb.toString();
    }
}
