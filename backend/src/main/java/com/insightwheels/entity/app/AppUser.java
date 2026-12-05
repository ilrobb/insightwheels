package com.insightwheels.entity.app;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "app_user", schema = "app")
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Salvata sempre in minuscolo (lo farà il service in registrazione).
    @Column(name = "email", length = 255, nullable = false, unique = true)
    private String email;

    @Column(name = "display_name", length = 50, nullable = false)
    private String displayName;

    // Hash BCrypt, MAI la password in chiaro.
    @Column(name = "password_hash", length = 100, nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", length = 20, nullable = false)
    private Role role = Role.USER;

    // Scelta Sì/No obbligatoria: Boolean (non boolean) così un "non scelto"
    // resta null e il DB lo rifiuta, invece di diventare false in silenzio.
    @Column(name = "newsletter_consent", nullable = false)
    private Boolean newsletterConsent;

    @Column(name = "newsletter_consent_at")
    private Instant newsletterConsentAt;

    // TIMESTAMPTZ -> Instant. Hibernate la valorizza da solo all'INSERT.
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
