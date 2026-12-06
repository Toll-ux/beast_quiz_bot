package best_quizbot.infrastructure.persistence.repository.springdata;

import best_quizbot.infrastructure.persistence.entity.AdminSessionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**Spring Data доступ к admin_sessions. Id — сам токен (String), а не surrogate-ключ.*/
@Repository
public interface SpringDataAdminSessionRepository extends JpaRepository<AdminSessionEntity, String> {

    /**Эквивалент findById(token) по имени — токен и так PK, но так явнее читается в вызывающем коде.*/
    Optional<AdminSessionEntity> findByToken(String token);

    /**deleteAllBy (не deleteBy), чтобы Spring Data не бросал исключение, если токена уже нет —
     * нужно для идемпотентности logout (см. AdminSessionRepository.deleteSession).*/
    void deleteAllByToken(String token);
}
