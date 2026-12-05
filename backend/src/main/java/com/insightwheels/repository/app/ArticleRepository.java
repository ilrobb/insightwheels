package com.insightwheels.repository.app;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.insightwheels.entity.app.Article;

public interface ArticleRepository extends JpaRepository<Article, Long> {

    // Pagina dell'articolo: /news/{slug}
    Optional<Article> findBySlug(String slug);

    // Creazione: lo slug generato dal titolo è già usato?
    boolean existsBySlug(String slug);
}
