package best_quizbot.infrastructure.persistence.repository.springdata;

import best_quizbot.domain.QuizStatus;
import best_quizbot.infrastructure.persistence.entity.QuizSessionEntity;
import best_quizbot.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class SpringDataQuizRepositoryTest {

    @Autowired
    private SpringDataQuizRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    private UserEntity createUser(long telegramId) {
        UserEntity user = new UserEntity(telegramId);
        return entityManager.persist(user);
    }

    private long nextSessionId = 1L;

    private QuizSessionEntity createSession(
            UserEntity user,
            QuizStatus status
    ) {
        QuizSessionEntity session = new QuizSessionEntity(
                nextSessionId++,
                user,
                LocalDateTime.now()
        );

        session.setStatus(status);

        return entityManager.persist(session);
    }

    @DisplayName("Возвращает активную сессию пользователя")
    @Test
    void shouldReturnActiveSessionForUser() {
        UserEntity user = createUser(123456789L);
        QuizSessionEntity session = createSession(
                user,
                QuizStatus.IN_PROGRESS
        );

        entityManager.flush();

        Optional<QuizSessionEntity> result = repository.findActiveSession(
                123456789L,
                Set.of(QuizStatus.IN_PROGRESS)
        );

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(session.getId());
    }

    @DisplayName("Не возвращает сессию другого пользователя")
    @Test
    void shouldNotReturnSessionForDifferentUser() {
        UserEntity user = createUser(123456789L);

        createSession(user, QuizStatus.IN_PROGRESS);

        entityManager.flush();

        Optional<QuizSessionEntity> result = repository.findActiveSession(
                987654321L,
                Set.of(QuizStatus.IN_PROGRESS)
        );

        assertThat(result).isEmpty();
    }

    @DisplayName("Не возвращает сессию с неподходящим статусом")
    @Test
    void shouldNotReturnSessionWithDifferentStatus() {
        UserEntity user = createUser(123456789L);

        createSession(user, QuizStatus.IN_PROGRESS);

        entityManager.flush();

        Optional<QuizSessionEntity> result = repository.findActiveSession(
                123456789L,
                Set.of(QuizStatus.FINISHED)
        );

        assertThat(result).isEmpty();
    }

    @DisplayName("Возвращает пустой Optional, если у пользователя нет сессий")
    @Test
    void shouldReturnEmptyWhenUserHasNoSessions() {
        Optional<QuizSessionEntity> result = repository.findActiveSession(
                123456789L,
                Set.of(QuizStatus.IN_PROGRESS)
        );

        assertThat(result).isEmpty();
    }

    @DisplayName("Учитывает несколько допустимых статусов")
    @Test
    void shouldReturnSessionWhenStatusMatchesOneOfSeveralStatuses() {
        UserEntity user = createUser(123456789L);

        QuizSessionEntity session = createSession(
                user,
                QuizStatus.IN_PROGRESS
        );

        entityManager.flush();

        Optional<QuizSessionEntity> result = repository.findActiveSession(
                123456789L,
                List.of(
                        QuizStatus.FINISHED,
                        QuizStatus.IN_PROGRESS
                )
        );

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(session.getId());
    }
}