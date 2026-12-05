package com.insightwheels.repository.app;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.insightwheels.entity.app.Article;
import com.insightwheels.entity.app.Comment;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    // Commenti sotto un articolo, dal più vecchio (usa l'indice idx_comment_article).
    List<Comment> findByArticleOrderByCreatedAtAsc(Article article);
}
