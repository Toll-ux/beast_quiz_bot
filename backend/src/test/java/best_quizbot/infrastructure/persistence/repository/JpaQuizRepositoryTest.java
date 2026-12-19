
package best_quizbot.infrastructure.persistence.repository;

import best_quizbot.application.user.dto.QuizSession;
import best_quizbot.domain.Question;
import best_quizbot.domain.Quiz;
import best_quizbot.domain.QuizStatus;

import best_quizbot.infrastructure.persistence.entity.QuestionEntity;
import best_quizbot.infrastructure.persistence.entity.QuizSessionEntity;
import best_quizbot.infrastructure.persistence.entity.UserEntity;

import best_quizbot.infrastructure.persistence.mapper.QuestionMapper;
import best_quizbot.infrastructure.persistence.mapper.QuizMapper;
import best_quizbot.infrastructure.persistence.mapper.QuizSessionMapper;

import best_quizbot.infrastructure.persistence.repository.springdata.SpringDataQuestionRepository;
import best_quizbot.infrastructure.persistence.repository.springdata.SpringDataQuizRepository;
import best_quizbot.infrastructure.persistence.repository.springdata.SpringDataUserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = "spring.datasource.url=jdbc:sqlite:file:jpa_quiz_repository_test?mode=memory&cache=shared&foreign_keys=on")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class JpaQuizRepositoryTest {

    private static final long TELEGRAM_ID = 123456789L;
    private static final long OTHER_TELEGRAM_ID = 987654321L;

    private static final int SESSION_ID = 100;
    private static final int QUESTION_COUNT = 2;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private SpringDataQuizRepository springDataQuizRepo;

    @Autowired
    private SpringDataUserRepository springDataUserRepo;

    @Autowired
    private SpringDataQuestionRepository springDataQuestionRepo;

    private JpaQuizRepository repository;

    private UserEntity user;
    private List<QuestionEntity> questionEntities;
    private List<Question> questions;

    @BeforeEach
    void setUp() {
        QuestionMapper questionMapper = new QuestionMapper();
        QuizMapper quizMapper = new QuizMapper(questionMapper);
        QuizSessionMapper quizSessionMapper =
                new QuizSessionMapper(quizMapper);

        repository = new JpaQuizRepository(
                springDataQuizRepo,
                springDataUserRepo,
                springDataQuestionRepo,
                quizSessionMapper
        );

        user = new UserEntity(TELEGRAM_ID);
        entityManager.persist(user);

        questionEntities = List.of(
                createQuestion("Question 1"),
                createQuestion("Question 2")
        );

        entityManager.flush();

        questions = questionEntities.stream()
                .map(entity -> new Question(
                        entity.getId(),
                        entity.getText(),
                        List.of("Answer A", "Answer B"),
                        Set.of(0)
                ))
                .toList();
    }

    private QuestionEntity createQuestion(String text) {
        QuestionEntity question = new QuestionEntity(text);

        question.addAnswer(0, "Answer A", true);
        question.addAnswer(1, "Answer B", false);

        return entityManager.persist(question);
    }

    private Quiz createQuiz(
            int score,
            int currentQuestionIndex,
            QuizStatus status
    ) {
        return Quiz.restore(
                questions,
                currentQuestionIndex,
                score,
                status
        );
    }

    private QuizSession createQuizSession(
            int sessionId,
            long telegramId,
            int score,
            QuizStatus status
    ) {
        return new QuizSession(
                sessionId,
                telegramId,
                createQuiz(score, 0, status),
                LocalDateTime.now()
        );
    }

    private QuizSessionEntity createSavedSession(
            int sessionId,
            UserEntity sessionUser,
            QuizStatus status
    ) {
        QuizSessionEntity entity = new QuizSessionEntity(
                (long) sessionId,
                sessionUser,
                LocalDateTime.now()
        );

        entity.setStatus(status);

        return entityManager.persist(entity);
    }

    // --------------------------------------------------
    // SAVE QUIZ SESSION
    // --------------------------------------------------

    @DisplayName("Успешное сохранение новой квиз-сессии")
    @Test
    void savesNewQuizSession() {
        QuizSession session = createQuizSession(
                SESSION_ID,
                TELEGRAM_ID,
                0,
                QuizStatus.IN_PROGRESS
        );

        repository.saveQuizSession(session);

        entityManager.flush();
        entityManager.clear();

        Optional<QuizSessionEntity> result =
                springDataQuizRepo.findById((long) SESSION_ID);

        assertTrue(result.isPresent());

        QuizSessionEntity saved = result.get();

        assertEquals(SESSION_ID, saved.getId());
        assertEquals(TELEGRAM_ID,
                saved.getUser().getTelegram_id());

        assertEquals(QuizStatus.IN_PROGRESS, saved.getStatus());
        assertEquals(0, saved.getScore());
        assertEquals(0, saved.getCurrent_question_position());

        assertEquals(QUESTION_COUNT, saved.getQuestions().size());
    }

    @DisplayName("Ошибка при сохранении null-сессии")
    @Test
    void throwsWhenSavingNullSession() {
        assertThrows(
                NullPointerException.class,
                () -> repository.saveQuizSession(null)
        );
    }

    @DisplayName("Ошибка при сохранении сессии с существующим ID")
    @Test
    void throwsWhenSavingSessionWithExistingId() {
        QuizSession session = createQuizSession(
                SESSION_ID,
                TELEGRAM_ID,
                0,
                QuizStatus.IN_PROGRESS
        );

        repository.saveQuizSession(session);

        entityManager.flush();

        assertThrows(
                IllegalStateException.class,
                () -> repository.saveQuizSession(session)
        );
    }

    @DisplayName("Ошибка при сохранении сессии несуществующего пользователя")
    @Test
    void throwsWhenSavingSessionForNonexistentUser() {
        QuizSession session = createQuizSession(
                SESSION_ID,
                OTHER_TELEGRAM_ID,
                0,
                QuizStatus.IN_PROGRESS
        );

        assertThrows(
                NoSuchElementException.class,
                () -> repository.saveQuizSession(session)
        );
    }

    @DisplayName("Ошибка при сохранении сессии с несуществующим вопросом")
    @Test
    void throwsWhenSavingSessionWithNonexistentQuestion() {
        Question missingQuestion = new Question(
                999999,
                "Missing question",
                List.of("Answer A", "Answer B"),
                Set.of(0)
        );

        Quiz quiz = Quiz.restore(
                List.of(missingQuestion),
                0,
                0,
                QuizStatus.IN_PROGRESS
        );

        QuizSession session = new QuizSession(
                SESSION_ID,
                TELEGRAM_ID,
                quiz,
                LocalDateTime.now()
        );

        assertThrows(
                NoSuchElementException.class,
                () -> repository.saveQuizSession(session)
        );
    }

    // --------------------------------------------------
    // UPDATE QUIZ SESSION
    // --------------------------------------------------

    @DisplayName("Успешное обновление существующей квиз-сессии")
    @Test
    void updatesExistingQuizSession() {
        QuizSession originalSession = createQuizSession(
                SESSION_ID,
                TELEGRAM_ID,
                0,
                QuizStatus.IN_PROGRESS
        );

        repository.saveQuizSession(originalSession);

        entityManager.flush();

        QuizSession updatedSession = new QuizSession(
                SESSION_ID,
                TELEGRAM_ID,
                createQuiz(10, 1, QuizStatus.FINISHED),
                originalSession.startDateTime()
        );

        repository.updateQuizSession(updatedSession);

        entityManager.flush();
        entityManager.clear();

        QuizSessionEntity result = springDataQuizRepo
                .findById((long) SESSION_ID)
                .orElseThrow();

        assertEquals(10, result.getScore());
        assertEquals(1, result.getCurrent_question_position());
        assertEquals(QuizStatus.FINISHED, result.getStatus());
    }

    @DisplayName("Ошибка при обновлении null-сессии")
    @Test
    void throwsWhenUpdatingNullSession() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repository.updateQuizSession(null)
        );
    }

    @DisplayName("Ошибка при обновлении несуществующей сессии")
    @Test
    void throwsWhenUpdatingNonexistentSession() {
        QuizSession session = createQuizSession(
                SESSION_ID,
                TELEGRAM_ID,
                0,
                QuizStatus.IN_PROGRESS
        );

        assertThrows(
                NoSuchElementException.class,
                () -> repository.updateQuizSession(session)
        );
    }

    @DisplayName("Ошибка при обновлении чужой квиз-сессии")
    @Test
    void throwsWhenUpdatingSessionBelongingToAnotherUser() {
        repository.saveQuizSession(
                createQuizSession(
                        SESSION_ID,
                        TELEGRAM_ID,
                        0,
                        QuizStatus.IN_PROGRESS
                )
        );

        entityManager.flush();

        QuizSession foreignSession = createQuizSession(
                SESSION_ID,
                OTHER_TELEGRAM_ID,
                10,
                QuizStatus.FINISHED
        );

        assertThrows(
                IllegalStateException.class,
                () -> repository.updateQuizSession(foreignSession)
        );
    }

    // --------------------------------------------------
    // FIND QUIZ SESSION
    // --------------------------------------------------

    @DisplayName("Успешное получение активной квиз-сессии пользователя")
    @Test
    void findsActiveQuizSessionByTelegramId() {
        QuizSession originalSession = createQuizSession(
                SESSION_ID,
                TELEGRAM_ID,
                5,
                QuizStatus.IN_PROGRESS
        );

        repository.saveQuizSession(originalSession);

        entityManager.flush();
        entityManager.clear();

        Optional<QuizSession> result =
                repository.findQuizSessionByTelegramId(TELEGRAM_ID);

        assertTrue(result.isPresent());

        QuizSession found = result.get();

        assertEquals(SESSION_ID, found.sessionId());
        assertEquals(TELEGRAM_ID, found.telegramId());

        assertEquals(5, found.quiz().getScore());
        assertEquals(QuizStatus.IN_PROGRESS, found.quiz().getStatus());

        assertEquals(QUESTION_COUNT, found.quiz().getQuestions().size());
    }

    @DisplayName("Возвращает пустой Optional, если активной сессии нет")
    @Test
    void returnsEmptyWhenNoActiveSessionExists() {
        repository.saveQuizSession(
                createQuizSession(
                        SESSION_ID,
                        TELEGRAM_ID,
                        0,
                        QuizStatus.FINISHED
                )
        );

        entityManager.flush();

        Optional<QuizSession> result =
                repository.findQuizSessionByTelegramId(TELEGRAM_ID);

        assertTrue(result.isEmpty());
    }

    @DisplayName("Возвращает пустой Optional, если пользователь не существует")
    @Test
    void returnsEmptyWhenUserDoesNotExist() {
        Optional<QuizSession> result =
                repository.findQuizSessionByTelegramId(OTHER_TELEGRAM_ID);

        assertTrue(result.isEmpty());
    }

    @DisplayName("Ошибка при поиске сессии с нулевым Telegram ID")
    @Test
    void throwsWhenTelegramIdIsZero() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repository.findQuizSessionByTelegramId(0)
        );
    }

    @DisplayName("Ошибка при поиске сессии с отрицательным Telegram ID")
    @Test
    void throwsWhenTelegramIdIsNegative() {
        assertThrows(
                IllegalArgumentException.class,
                () -> repository.findQuizSessionByTelegramId(-1)
        );
    }

    @DisplayName("Возвращает сессию со статусом NOT_STARTED")
    @Test
    void findsNotStartedSession() {
        repository.saveQuizSession(
                createQuizSession(
                        SESSION_ID,
                        TELEGRAM_ID,
                        0,
                        QuizStatus.NOT_STARTED
                )
        );

        entityManager.flush();

        Optional<QuizSession> result =
                repository.findQuizSessionByTelegramId(TELEGRAM_ID);

        assertTrue(result.isPresent());
        assertEquals(
                QuizStatus.NOT_STARTED,
                result.get().quiz().getStatus()
        );
    }
}
