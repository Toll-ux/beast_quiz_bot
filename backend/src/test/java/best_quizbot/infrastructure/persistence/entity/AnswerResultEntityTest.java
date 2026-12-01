package best_quizbot.infrastructure.persistence.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = "spring.datasource.url=jdbc:sqlite:file:answer_result_entity_test?mode=memory&cache=shared&foreign_keys=on")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class AnswerResultEntityTest {

    @Autowired
    private TestEntityManager entityManager;

    private QuestionEntity question;
    private QuizSessionEntity session;
    private QuizSessionQuestionEntity sessionQuestion;
    private QuestionAnswersEntity selectedOption;
    private AnswerResultEntity answerResult;

    private LocalDateTime answeredAt;

    @BeforeEach
    void setUp() {
        question = new QuestionEntity(
                "Из перечисленных имен выберите имена участников проекта."
        );

        question.addAnswer(0, "Дима", true);
        question.addAnswer(1, "Андрей", false);
        question.addAnswer(2, "Саша", true);
        question.addAnswer(3, "Кира", true);

        entityManager.persist(question);
        entityManager.flush();

        selectedOption = question.getAnswers().get(0);

        // Создаем пользователя и сессию
        UserEntity user = new UserEntity(1234L);

        entityManager.persist(user);
        entityManager.flush();

        session = new QuizSessionEntity(
                1L,
                user,
                LocalDateTime.of(2026, 12, 1, 15, 0)
        );

        entityManager.persist(session);
        entityManager.flush();

        // Добавляем вопрос в сессию
        sessionQuestion = new QuizSessionQuestionEntity(
                session,
                question,
                1
        );
        ReflectionTestUtils.setField(sessionQuestion, "id", new QuizSessionQuestionId(session.getId(), question.getId()));

        entityManager.persist(sessionQuestion);
        entityManager.flush();

        answeredAt = LocalDateTime.of(2026, 12, 1, 15, 30);

        answerResult = new AnswerResultEntity(
                sessionQuestion,
                selectedOption,
                answeredAt
        );
    }

    @DisplayName("Конструктор создает результат ответа с корректными значениями")
    @Test
    void constructor() {
        assertNotNull(answerResult);

        assertSame(sessionQuestion, answerResult.getSession_question());
        assertSame(selectedOption, answerResult.getSelected_option());
        assertEquals(answeredAt, answerResult.getAnswered_at());

        assertNull(answerResult.getId());
    }

    @DisplayName("Конструктор отклоняет null вместо вопроса сессии")
    @Test
    void constructorWithNullSessionQuestion() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new AnswerResultEntity(
                        null,
                        selectedOption,
                        answeredAt
                )
        );
    }

    @DisplayName("Конструктор отклоняет null вместо выбранного варианта ответа")
    @Test
    void constructorWithNullSelectedOption() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new AnswerResultEntity(
                        sessionQuestion,
                        null,
                        answeredAt
                )
        );
    }

    @DisplayName("Конструктор отклоняет null вместо даты ответа")
    @Test
    void constructorWithNullAnsweredAt() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new AnswerResultEntity(
                        sessionQuestion,
                        selectedOption,
                        null
                )
        );
    }

    @DisplayName("Геттер возвращает вопрос сессии")
    @Test
    void getSessionQuestion() {
        assertNotNull(answerResult.getSession_question());
        assertSame(sessionQuestion, answerResult.getSession_question());

        assertEquals(
                sessionQuestion.getId(),
                answerResult.getSession_question().getId()
        );
    }

    @DisplayName("Геттер возвращает выбранный вариант ответа")
    @Test
    void getSelectedOption() {
        assertNotNull(answerResult.getSelected_option());
        assertSame(selectedOption, answerResult.getSelected_option());

        assertEquals(
                selectedOption.getId(),
                answerResult.getSelected_option().getId()
        );
    }

    @DisplayName("Изменение даты ответа сохраняет корректное значение")
    @Test
    void setAnsweredAt() {
        LocalDateTime newAnsweredAt =
                LocalDateTime.of(2026, 12, 2, 10, 15);

        answerResult.setAnswered_at(newAnsweredAt);

        assertEquals(newAnsweredAt, answerResult.getAnswered_at());
    }

    @DisplayName("Изменение даты ответа отклоняет null")
    @Test
    void setAnsweredAtWithNullValue() {
        assertThrows(
                IllegalArgumentException.class,
                () -> answerResult.setAnswered_at(null)
        );

        assertEquals(answeredAt, answerResult.getAnswered_at());
    }

    @DisplayName("Геттер возвращает дату ответа")
    @Test
    void getAnsweredAt() {
        assertNotNull(answerResult.getAnswered_at());
        assertEquals(answeredAt, answerResult.getAnswered_at());
    }

    @DisplayName("Сохраненному результату ответа присваивается уникальный идентификатор")
    @Test
    void getId() {
        AnswerResultEntity secondAnswerResult = new AnswerResultEntity(
                sessionQuestion,
                question.getAnswers().get(2),
                answeredAt.plusMinutes(1)
        );

        entityManager.persist(answerResult);
        entityManager.persist(secondAnswerResult);
        entityManager.flush();

        assertNotNull(answerResult.getId());
        assertNotEquals(0, answerResult.getId());

        assertNotNull(secondAnswerResult.getId());
        assertNotEquals(0, secondAnswerResult.getId());

        assertNotEquals(answerResult.getId(), secondAnswerResult.getId());
    }

    @DisplayName("Сохраненный результат ответа корректно восстанавливается из базы данных")
    @Test
    void persistAndFind() {
        entityManager.persist(answerResult);
        entityManager.flush();

        Long answerResultId = answerResult.getId();

        entityManager.clear();

        AnswerResultEntity savedAnswerResult =
                entityManager.find(AnswerResultEntity.class, answerResultId);

        assertNotNull(savedAnswerResult);

        assertEquals(answerResultId, savedAnswerResult.getId());

        assertEquals(
                sessionQuestion.getId(),
                savedAnswerResult.getSession_question().getId()
        );

        assertEquals(
                selectedOption.getId(),
                savedAnswerResult.getSelected_option().getId()
        );

        assertEquals(
                answeredAt,
                savedAnswerResult.getAnswered_at()
        );
    }

    @DisplayName("Изменение даты ответа сохраняется в базе данных")
    @Test
    void updateAnsweredAt() {
        entityManager.persist(answerResult);
        entityManager.flush();

        LocalDateTime newAnsweredAt =
                LocalDateTime.of(2026, 12, 2, 10, 15);

        answerResult.setAnswered_at(newAnsweredAt);

        entityManager.flush();
        entityManager.clear();

        AnswerResultEntity savedAnswerResult =
                entityManager.find(
                        AnswerResultEntity.class,
                        answerResult.getId()
                );

        assertNotNull(savedAnswerResult);
        assertEquals(newAnsweredAt, savedAnswerResult.getAnswered_at());
    }
}
