
package best_quizbot.infrastructure.persistence.repository.springdata;

import best_quizbot.infrastructure.persistence.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SpringDataUserRepository
        extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByTelegramId(long telegramId);

    Optional<UserEntity> findById(long userId);

    boolean existsByTelegramId(long telegramId);

    void deleteByTelegramId(long telegramId);
}
