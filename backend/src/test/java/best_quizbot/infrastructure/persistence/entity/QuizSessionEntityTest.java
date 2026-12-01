
package best_quizbot.infrastructure.persistence.entity;

import best_quizbot.domain.QuizStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class QuizSessionEntityTest {

    @Autowired
    private TestEntityManager entityManager;

    private UserEntity user;
    private QuizSessionEntity session;
    private QuizSessionEntity secondSession;

    private LocalDateTime startedAt;

    @BeforeEach
    void setUp() {
        user = new UserEntity((long) 1234);

        entityManager.persist(user);
        entityManager.flush();

        startedAt = LocalDateTime.of(2026, 1, 15, 10, 30);

        session = new QuizSessionEntity(
                1L,
                user,
                startedAt
        );

        secondSession = new QuizSessionEntity(
                2L,
                user,
                LocalDateTime.of(2026, 1, 16, 12, 0)
        );

        entityManager.persist(session);
        entityManager.persist(secondSession);
        entityManager.flush();
    }

    @DisplayName("Конструктор отклоняет отрицательный идентификатор")
    @Test
    void constructorWithNegativeId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new QuizSessionEntity(-1L, user, startedAt)
        );
    }

    @DisplayName("Конструктор допускает нулевой идентификатор")
    @Test
    void constructorWithZeroId() {
        assertDoesNotThrow(
                () -> new QuizSessionEntity(0L, user, startedAt)
        );
    }

    @DisplayName("Конструктор отклоняет null вместо пользователя")
    @Test
    void constructorWithNullUser() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new QuizSessionEntity(1L, null, startedAt)
        );
    }

    @DisplayName("Конструктор отклоняет null вместо даты начала")
    @Test
    void constructorWithNullStartedAt() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new QuizSessionEntity(1L, user, null)
        );
    }

    @DisplayName("Новая сессия имеет правильные значения по умолчанию")
    @Test
    void defaultValues() {
        QuizSessionEntity newSession = new QuizSessionEntity(
                3L,
                user,
                startedAt
        );

        assertEquals(QuizStatus.NOT_STARTED, newSession.getStatus());
        assertEquals(0, newSession.getScore());
        assertEquals(0, newSession.getCurrent_question_position());
        assertNotNull(newSession.getQuestions());
        assertEquals(0, newSession.getQuestions().size());
        assertTrue(newSession.getFinished_at().isEmpty());
    }

    @DisplayName("Геттер возвращает идентификатор сессии")
    @Test
    void getId() {
        assertEquals(1L, session.getId());
        assertEquals(2L, secondSession.getId());
    }

    @DisplayName("Геттер возвращает пользователя сессии")
    @Test
    void getUser() {
        assertNotNull(session.getUser());
        assertEquals(user.getId(), session.getUser().getId());

        assertNotNull(secondSession.getUser());
        assertEquals(user.getId(), secondSession.getUser().getId());
    }

    @DisplayName("Геттер возвращает дату начала сессии")
    @Test
    void getStartedAt() {
        assertNotNull(session.getStarted_at());
        assertEquals(startedAt, session.getStarted_at());

        assertEquals(
                LocalDateTime.of(2026, 1, 16, 12, 0),
                secondSession.getStarted_at()
        );
    }

    @DisplayName("Геттер возвращает пустой Optional для незавершенной сессии")
    @Test
    void getFinishedAtWhenNotFinished() {
        assertNotNull(session.getFinished_at());
        assertTrue(session.getFinished_at().isEmpty());
    }

    @DisplayName("Изменение даты завершения сохраняет корректное значение")
    @Test
    void setFinishedAt() {
        LocalDateTime finishedAt =
                LocalDateTime.of(2026, 1, 15, 11, 30);

        session.setFinished_at(finishedAt);

        assertTrue(session.getFinished_at().isPresent());
        assertEquals(finishedAt, session.getFinished_at().get());
    }

    @DisplayName("Изменение даты завершения на null возвращает пустой Optional")
    @Test
    void setFinishedAtWithNull() {
        session.setFinished_at(
                LocalDateTime.of(2026, 1, 15, 11, 30)
        );

        session.setFinished_at(null);

        assertTrue(session.getFinished_at().isEmpty());
    }

    @DisplayName("Изменение статуса сохраняет корректное значение")
    @Test
    void setStatus() {
        session.setStatus(QuizStatus.IN_PROGRESS);
        assertEquals(QuizStatus.IN_PROGRESS, session.getStatus());

        session.setStatus(QuizStatus.FINISHED);
        assertEquals(QuizStatus.FINISHED, session.getStatus());

        session.setStatus(QuizStatus.ABORTED);
        assertEquals(QuizStatus.ABORTED, session.getStatus());

        session.setStatus(QuizStatus.NOT_STARTED);
        assertEquals(QuizStatus.NOT_STARTED, session.getStatus());
    }

    @DisplayName("Изменение результата сохраняет корректное значение")
    @Test
    void setScore() {
        session.setScore(10);
        assertEquals(10, session.getScore());

        session.setScore(25);
        assertEquals(25, session.getScore());

        session.setScore(0);
        assertEquals(0, session.getScore());
    }

    @DisplayName("Изменение текущей позиции вопроса сохраняет корректное значение")
    @Test
    void setCurrentQuestionPosition() {
        session.setCurrent_question_position(1);
        assertEquals(1, session.getCurrent_question_position());

        session.setCurrent_question_position(5);
        assertEquals(5, session.getCurrent_question_position());

        session.setCurrent_question_position(0);
        assertEquals(0, session.getCurrent_question_position());
    }

    @DisplayName("Геттер возвращает список вопросов сессии")
    @Test
    void getQuestions() {
        assertNotNull(session.getQuestions());
        assertEquals(0, session.getQuestions().size());

        assertNotNull(secondSession.getQuestions());
        assertEquals(0, secondSession.getQuestions().size());
    }

    @DisplayName("Установка списка вопросов сохраняет переданные вопросы")
    @Test
    void setQuestions() {
        QuizSessionQuestionEntity question1 =
                new QuizSessionQuestionEntity(session, new QuestionEntity("Question1"), 1);

        QuizSessionQuestionEntity question2 =
                new QuizSessionQuestionEntity(session, new QuestionEntity("Question2"), 1);

        session.setQuestions(List.of(question1, question2));

        assertEquals(2, session.getQuestions().size());
        assertSame(question1, session.getQuestions().get(0));
        assertSame(question2, session.getQuestions().get(1));
    }

    @DisplayName("Установка списка вопросов создает независимую копию списка")
    @Test
    void setQuestionsCreatesCopy() {
        List<QuizSessionQuestionEntity> questions =
                new ArrayList<>(List.of(
                        new QuizSessionQuestionEntity(
                                session,
                                new QuestionEntity("Question"),
                                1
                        )
                ));

        session.setQuestions(questions);

        assertNotSame(questions, session.getQuestions());

        assertThrows(
                UnsupportedOperationException.class,
                () -> session.getQuestions().add(null)
        );

        questions.clear();
        assertEquals(1, session.getQuestions().size());
    }


    @DisplayName("Сохраненным сессиям присваиваются корректные идентификаторы")
    @Test
    void persistence() {
        QuizSessionEntity foundSession =
                entityManager.find(QuizSessionEntity.class, 1L);

        QuizSessionEntity foundSecondSession =
                entityManager.find(QuizSessionEntity.class, 2L);

        assertNotNull(foundSession);
        assertNotNull(foundSecondSession);

        assertEquals(1L, foundSession.getId());
        assertEquals(2L, foundSecondSession.getId());
    }

    @DisplayName("Сессия сохраняет свои значения после повторной загрузки")
    @Test
    void persistenceOfFields() {
        session.setStatus(QuizStatus.IN_PROGRESS);
        session.setScore(15);
        session.setCurrent_question_position(3);

        LocalDateTime finishedAt =
                LocalDateTime.of(2026, 1, 15, 11, 30);

        session.setFinished_at(finishedAt);

        entityManager.flush();
        entityManager.clear();

        QuizSessionEntity foundSession =
                entityManager.find(QuizSessionEntity.class, 1L);

        assertNotNull(foundSession);
        assertEquals(QuizStatus.IN_PROGRESS, foundSession.getStatus());
        assertEquals(15, foundSession.getScore());
        assertEquals(3, foundSession.getCurrent_question_position());
        assertEquals(startedAt, foundSession.getStarted_at());
        assertEquals(finishedAt, foundSession.getFinished_at().orElseThrow());
        assertEquals(user.getId(), foundSession.getUser().getId());
    }
}
