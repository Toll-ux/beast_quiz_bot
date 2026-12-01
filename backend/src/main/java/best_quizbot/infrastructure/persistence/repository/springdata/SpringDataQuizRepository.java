package best_quizbot.infrastructure.persistence.repository.springdata;

import best_quizbot.domain.QuizStatus;
import best_quizbot.infrastructure.persistence.entity.QuizSessionEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Optional;

@Repository
public interface SpringDataQuizRepository
        extends JpaRepository<QuizSessionEntity, Long> {

    @Query("""
        SELECT s
        FROM QuizSessionEntity s
        WHERE s.user.telegram_id = :telegramId
          AND s.status IN :statuses
        """)
    Optional<QuizSessionEntity> findActiveSession(
            @Param("telegramId") long telegramId,
            @Param("statuses") Collection<QuizStatus> statuses
    );
}