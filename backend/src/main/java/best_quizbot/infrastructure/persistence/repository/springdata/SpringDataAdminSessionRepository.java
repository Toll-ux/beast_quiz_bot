package best_quizbot.infrastructure.persistence.repository.springdata;

import best_quizbot.infrastructure.persistence.entity.AdminSessionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SpringDataAdminSessionRepository extends JpaRepository<AdminSessionEntity, String> {
    Optional<AdminSessionEntity> findByToken(String token);

    void deleteAllByToken(String token);
}
