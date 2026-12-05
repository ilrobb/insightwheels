package com.insightwheels.entity.app;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "article", schema = "app")
public class Article {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private AppUser author;

    // Chi l'ha modificato per ultimo (aggiunta in V2). Null finché nessuno lo modifica.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    private AppUser updatedBy;

    @Column(name = "title", length = 200, nullable = false)
    private String title;

    // Per l'URL: /news/verstappen-vince-a-monza
    @Column(name = "slug", length = 220, nullable = false, unique = true)
    private String slug;

    @Column(name = "summary", length = 500)
    private String summary;

    // TEXT in PostgreSQL: senza length, altrimenti Hibernate si aspetta un VARCHAR.
    @Column(name = "body", nullable = false, columnDefinition = "TEXT")
    private String body;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private ArticleStatus status = ArticleStatus.DRAFT;

    // Valorizzata dal service quando l'articolo passa a PUBLISHED.
    @Column(name = "published_at")
    private Instant publishedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    // Hibernate la aggiorna da solo a ogni UPDATE.
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
