package com.insightwheels.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Accende i job pianificati: senza @EnableScheduling Spring ignora
 * tutte le annotazioni @Scheduled e i job non partono mai.
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
