package best_quizbot.infrastructure.persistence.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class QuizSessionQuestionEntityTest {

    @Autowired
    private TestEntityManager entityManager;

    private QuizSessionQuestionEntity quizSessionQuestionEntity;
    private QuizSessionEntity quizSessionEntity;
    private QuestionEntity question;

    @BeforeEach
    void setUp() {
        UserEntity user = new UserEntity(123456789L);
        entityManager.persist(user);

        quizSessionEntity = new QuizSessionEntity(1L, user, LocalDateTime.now());
        entityManager.persist(quizSessionEntity);

        question = new QuestionEntity("Question text");
        entityManager.persist(question);

        quizSessionQuestionEntity = new QuizSessionQuestionEntity(quizSessionEntity, question, 0);

        entityManager.persist(quizSessionQuestionEntity);
        entityManager.flush();
    }

    @DisplayName("Конструктор создаёт и сохраняет QuizSessionQuestionEntity с корректными session, question и position")
    @Test
    void constructor() {
        QuizSessionQuestionEntity qsqe = entityManager.find(QuizSessionQuestionEntity.class,
                quizSessionQuestionEntity.getId());

        assertNotNull(qsqe);
        assertEquals(quizSessionQuestionEntity.getId(), qsqe.getId());
        assertEquals(quizSessionEntity, qsqe.getSession());
        assertEquals(question, qsqe.getQuestion());
        assertEquals(0, qsqe.getPosition());
        assertEquals(0, qsqe.getAnswerResults().size());
    }

    @DisplayName("Конструктор выбрасывает исключение, если session == null")
    @Test
    void constructorWithNullSession() {
        IllegalArgumentException throwable = assertThrows(IllegalArgumentException.class, () ->
                new QuizSessionQuestionEntity(null, question, 0));
        assertEquals("Quiz session must not be null", throwable.getMessage());
    }

    @DisplayName("Конструктор выбрасывает исключение, если question == null")
    @Test
    void constructorWithNullQuestion() {
        IllegalArgumentException throwable = assertThrows(IllegalArgumentException.class, () ->
                new QuizSessionQuestionEntity(quizSessionEntity, null, 0));
        assertEquals("Question must not be null", throwable.getMessage());
    }

    @DisplayName("Конструктор выбрасывает исключение, если position отрицательный")
    @ParameterizedTest(name = "position = {0}")
    @ValueSource(ints = {-1, -100, -2})
    void constructorWithNegativePosition(int position) {
        IllegalArgumentException throwable = assertThrows(IllegalArgumentException.class, () ->
                new QuizSessionQuestionEntity(quizSessionEntity, question, position));
        assertEquals("Position must be nonnegative", throwable.getMessage());
    }

    @DisplayName("Конструктор не выбрасывает исключение для неотрицательного position")
    @ParameterizedTest(name = "position = {0}")
    @ValueSource(ints = {0, 100})
    void constructorWithNonNegativePosition(int position) {
        assertDoesNotThrow(() -> new QuizSessionQuestionEntity(quizSessionEntity, question, position));
    }

    @DisplayName("setPosition выбрасывает исключение для отрицательного значения")
    @Test
    void setPositionWithNegativePos() {
        IllegalArgumentException throwable = assertThrows(IllegalArgumentException.class, () ->
                quizSessionQuestionEntity.setPosition(-1));
        assertEquals("Position must be nonnegative", throwable.getMessage());
    }

    @DisplayName("setPosition сохраняет новое неотрицательное значение в БД")
    @ParameterizedTest(name = "position = {0}")
    @ValueSource(ints = {0, 1, 2})
    void setPositionWithNonNegativePos(int position) {
        quizSessionQuestionEntity.setPosition(position);
        entityManager.flush();
        entityManager.clear();

        QuizSessionQuestionEntity qsqe = entityManager.find(QuizSessionQuestionEntity.class, quizSessionQuestionEntity.getId());
        assertEquals(position, qsqe.getPosition());
    }

    @DisplayName("addAnswerResult добавляет результат ответа, принадлежащий этому вопросу сессии")
    @Test
    void addAnswerResult() {
        QuestionAnswersEntity option = question.addAnswer(0, "Answer text", true);
        entityManager.persist(question);
        entityManager.flush();

        AnswerResultEntity result = new AnswerResultEntity(
                quizSessionQuestionEntity, option, LocalDateTime.now());

        quizSessionQuestionEntity.addAnswerResult(result);

        assertEquals(1, quizSessionQuestionEntity.getAnswerResults().size());
        assertSame(result, quizSessionQuestionEntity.getAnswerResults().get(0));
    }

    @DisplayName("addAnswerResult выбрасывает исключение, если result == null")
    @Test
    void addAnswerResultWithNull() {
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class,
                () -> quizSessionQuestionEntity.addAnswerResult(null));
        assertEquals("Result must not be null", thrown.getMessage());
        assertEquals(0, quizSessionQuestionEntity.getAnswerResults().size());
    }

    @DisplayName("addAnswerResult выбрасывает исключение, если результат принадлежит другому вопросу сессии")
    @Test
    void addAnswerResultBelongingToAnotherSessionQuestion() {
        QuestionAnswersEntity option = question.addAnswer(0, "Answer text", true);
        entityManager.persist(question);

        QuestionEntity anotherQuestion = new QuestionEntity("Another question text");
        entityManager.persist(anotherQuestion);

        QuizSessionQuestionEntity anotherSessionQuestion =
                new QuizSessionQuestionEntity(quizSessionEntity, anotherQuestion, 5);
        entityManager.persist(anotherSessionQuestion);
        entityManager.flush();

        AnswerResultEntity result = new AnswerResultEntity(
                anotherSessionQuestion, option, LocalDateTime.now());

        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class,
                () -> quizSessionQuestionEntity.addAnswerResult(result));
        assertEquals("Answer result belongs to another session question", thrown.getMessage());
        assertEquals(0, quizSessionQuestionEntity.getAnswerResults().size());
    }

    @DisplayName("removeAnswerResult удаляет ранее добавленный результат ответа")
    @Test
    void removeAnswerResult() {
        QuestionAnswersEntity option = question.addAnswer(0, "Answer text", true);
        entityManager.persist(question);
        entityManager.flush();

        AnswerResultEntity result = new AnswerResultEntity(
                quizSessionQuestionEntity, option, LocalDateTime.now());
        quizSessionQuestionEntity.addAnswerResult(result);

        quizSessionQuestionEntity.removeAnswerResult(result);

        assertEquals(0, quizSessionQuestionEntity.getAnswerResults().size());
    }

    @DisplayName("removeAnswerResult не бросает исключение, если результата нет в списке")
    @Test
    void removeAnswerResultNotPresent() {
        QuestionAnswersEntity option = question.addAnswer(0, "Answer text", true);
        entityManager.persist(question);
        entityManager.flush();

        AnswerResultEntity result = new AnswerResultEntity(
                quizSessionQuestionEntity, option, LocalDateTime.now());

        assertDoesNotThrow(() -> quizSessionQuestionEntity.removeAnswerResult(result));
        assertEquals(0, quizSessionQuestionEntity.getAnswerResults().size());
    }
}
