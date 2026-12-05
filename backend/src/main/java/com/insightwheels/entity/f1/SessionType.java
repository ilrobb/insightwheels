package com.insightwheels.entity.f1;

/**
 * Tipo di sessione di un risultato: gara della domenica o sprint.
 * Nel DB è la colonna race_result.session (VARCHAR con CHECK).
 */
public enum SessionType {
    RACE,
    SPRINT
}
