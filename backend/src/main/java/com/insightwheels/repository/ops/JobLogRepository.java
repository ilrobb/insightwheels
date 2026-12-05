package com.insightwheels.repository.ops;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.insightwheels.entity.ops.JobLog;
import com.insightwheels.entity.ops.JobStatus;

public interface JobLogRepository extends JpaRepository<JobLog, Long> {

    // Job ogni 15 minuti: i KO ancora da notificare agli admin
    // (usa l'indice parziale idx_job_log_ko_to_notify).
    List<JobLog> findByStatusAndNotifiedAtIsNullOrderByStartedAtAsc(JobStatus status);
}
