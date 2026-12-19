
package best_quizbot.infrastructure.persistence.mapper;

import best_quizbot.application.user.dto.QuizSession;
import best_quizbot.domain.Question;
import best_quizbot.domain.Quiz;
import best_quizbot.domain.QuizStatus;
import best_quizbot.infrastructure.persistence.entity.QuestionEntity;
import best_quizbot.infrastructure.persistence.entity.QuizSessionEntity;
import best_quizbot.infrastructure.persistence.entity.QuizSessionQuestionEntity;
import best_quizbot.infrastructure.persistence.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class QuizSessionMapperTest {

    private QuizSessionMapper mapper;

    @BeforeEach
    void setUp() {
        QuestionMapper questionMapper = new QuestionMapper();
        QuizMapper quizMapper = new QuizMapper(questionMapper);
        mapper = new QuizSessionMapper(quizMapper);
    }

    // toDomain()

    @DisplayName("toDomain: Все поля правильно переносятся в QuizSession")
    @Test
    void toDomainMapsAllFields() throws Exception {
        UserEntity user = new UserEntity(12345L);

        QuizSessionEntity entity = new QuizSessionEntity(
                10L,
                user,
                LocalDateTime.of(2026, 12, 1, 12, 0)
        );

        QuestionEntity secondQuestion =
                createQuestionEntity(2, "Second question");

        QuestionEntity firstQuestion =
                createQuestionEntity(1, "First question");

        // Добавляем вопросы намеренно не по порядку.
        entity.getQuestions().add(
                new QuizSessionQuestionEntity(entity, secondQuestion, 1)
        );

        entity.getQuestions().add(
                new QuizSessionQuestionEntity(entity, firstQuestion, 0)
        );

        entity.setStatus(QuizStatus.FINISHED);
        entity.setScore(20);
        entity.setCurrent_question_position(1);

        QuizSession result = mapper.toDomain(entity);

        assertAll(
                () -> assertEquals(10, result.sessionId()),
                () -> assertEquals(12345L, result.telegramId()),
                () -> assertEquals(
                        LocalDateTime.of(2026, 12, 1, 12, 0),
                        result.startDateTime()
                ),
                () -> assertEquals(QuizStatus.FINISHED, result.quiz().getStatus()),
                () -> assertEquals(20, result.quiz().getScore()),
                () -> assertEquals(1, result.quiz().getCurrentQuestionIndex()),
                () -> assertEquals(
                        List.of(1, 2),
                        result.quiz().getQuestions().stream()
                                .map(Question::id)
                                .toList()
                )
        );
    }

    @DisplayName("toDomain: Выброс исключения при null вместо Entity")
    @Test
    void toDomainThrowsExceptionWhenEntityIsNull() {
        assertThrows(
                NullPointerException.class,
                () -> mapper.toDomain(null)
        );
    }

    @DisplayName("toDomain: ID сессии за пределами диапазона int")
    @Test
    void toDomainThrowsExceptionWhenSessionIdDoesNotFitIntoInt() {
        UserEntity user = new UserEntity(12345L);

        QuizSessionEntity entity = new QuizSessionEntity(
                Long.MAX_VALUE,
                user,
                LocalDateTime.now()
        );

        assertThrows(
                ArithmeticException.class,
                () -> mapper.toDomain(entity)
        );
    }

    // toEntity()

    @DisplayName("toEntity: Все поля правильно переносятся в QuizSessionEntity")
    @Test
    void toEntityMapsAllFieldsAndQuestions() throws Exception {
        UserEntity user = new UserEntity(12345L);

        LocalDateTime startDateTime =
                LocalDateTime.of(2026, 12, 1, 12, 0);

        Quiz quiz = createFinishedQuiz();

        QuizSession session = new QuizSession(
                10,
                12345L,
                quiz,
                startDateTime
        );

        QuestionEntity firstQuestion =
                createQuestionEntity(1, "First question");

        QuestionEntity secondQuestion =
                createQuestionEntity(2, "Second question");

        Map<Integer, QuestionEntity> questions = Map.of(
                1, firstQuestion,
                2, secondQuestion
        );

        AtomicInteger resolverCalls = new AtomicInteger(0);

        QuizSessionEntity result = mapper.toEntity(
                session,
                user,
                id -> {
                    resolverCalls.incrementAndGet();
                    return questions.get(id);
                }
        );

        assertAll(
                () -> assertEquals(10L, result.getId()),
                () -> assertSame(user, result.getUser()),
                () -> assertEquals(startDateTime, result.getStarted_at()),
                () -> assertEquals(10, result.getScore()),
                () -> assertEquals(QuizStatus.FINISHED, result.getStatus()),
                () -> assertEquals(1, result.getCurrent_question_position()),
                () -> assertEquals(2, result.getQuestions().size()),
                () -> assertEquals(2, resolverCalls.get())
        );

        List<QuizSessionQuestionEntity> sessionQuestions =
                result.getQuestions();

        assertAll(
                () -> assertSame(result, sessionQuestions.get(0).getSession()),
                () -> assertSame(firstQuestion, sessionQuestions.get(0).getQuestion()),
                () -> assertEquals(0, sessionQuestions.get(0).getPosition()),

                () -> assertSame(result, sessionQuestions.get(1).getSession()),
                () -> assertSame(secondQuestion, sessionQuestions.get(1).getQuestion()),
                () -> assertEquals(1, sessionQuestions.get(1).getPosition())
        );
    }

    @DisplayName("toEntity: Проверка null для Session")
    @Test
    void toEntityThrowsExceptionWhenSessionIsNull() {
        UserEntity user = new UserEntity(12345L);

        assertThrows(
                NullPointerException.class,
                () -> mapper.toEntity(
                        null,
                        user,
                        id -> null
                )
        );
    }

    @DisplayName("toEntity: Проверка null для User")
    @Test
    void toEntityThrowsExceptionWhenUserIsNull() {
        QuizSession session = new QuizSession(
                10,
                12345L,
                createFinishedQuiz(),
                LocalDateTime.now()
        );

        assertThrows(
                NullPointerException.class,
                () -> mapper.toEntity(
                        session,
                        null,
                        id -> null
                )
        );
    }

    @DisplayName("toEntity: Проверка null для QuestionResolver")
    @Test
    void toEntityThrowsExceptionWhenQuestionResolverIsNull() {
        QuizSession session = new QuizSession(
                10,
                12345L,
                createFinishedQuiz(),
                LocalDateTime.now()
        );

        UserEntity user = new UserEntity(12345L);

        assertThrows(
                NullPointerException.class,
                () -> mapper.toEntity(session, user, null)
        );
    }

    @DisplayName("toEntity: Отсутствующий вопрос (проверка null)")
    @Test
    void toEntityThrowsExceptionWhenQuestionIsNotFound() {
        QuizSession session = new QuizSession(
                10,
                12345L,
                createFinishedQuiz(),
                LocalDateTime.now()
        );

        UserEntity user = new UserEntity(12345L);

        assertThrows(
                NullPointerException.class,
                () -> mapper.toEntity(
                        session,
                        user,
                        id -> null
                )
        );
    }

    @DisplayName("toEntity: Resolver возвращает вопрос с неправильным ID")
    @Test
    void toEntityThrowsExceptionWhenResolverReturnsWrongQuestionId()
            throws Exception {

        QuizSession session = new QuizSession(
                10,
                12345L,
                createFinishedQuiz(),
                LocalDateTime.now()
        );

        UserEntity user = new UserEntity(12345L);

        QuestionEntity wrongQuestion =
                createQuestionEntity(999, "Wrong question");

        assertThrows(
                IllegalArgumentException.class,
                () -> mapper.toEntity(
                        session,
                        user,
                        id -> wrongQuestion
                )
        );
    }

    // updateEntity()

    @DisplayName("updateEntity: Обновляется состояние квиза не меняя других данных сессии")
    @Test
    void updateEntityUpdatesQuizStateWithoutChangingSessionData()
            throws Exception {

        UserEntity user = new UserEntity(12345L);

        LocalDateTime startDateTime =
                LocalDateTime.of(2026, 12, 1, 12, 0);

        QuizSessionEntity entity = new QuizSessionEntity(
                10L,
                user,
                startDateTime
        );

        QuestionEntity oldQuestion =
                createQuestionEntity(1, "Old question");

        QuizSessionQuestionEntity oldSessionQuestion =
                new QuizSessionQuestionEntity(entity, oldQuestion, 0);

        entity.getQuestions().add(oldSessionQuestion);

        Quiz quiz = createFinishedQuiz();

        QuizSession session = new QuizSession(
                10,
                12345L,
                quiz,
                LocalDateTime.now()
        );

        mapper.updateEntity(session, entity);

        assertAll(
                // Обновилось состояние квиза.
                () -> assertEquals(10, entity.getScore()),
                () -> assertEquals(QuizStatus.FINISHED, entity.getStatus()),
                () -> assertEquals(1, entity.getCurrent_question_position()),

                // Не изменились данные самой сессии.
                () -> assertEquals(10L, entity.getId()),
                () -> assertSame(user, entity.getUser()),
                () -> assertEquals(startDateTime, entity.getStarted_at()),

                // Набор вопросов остался прежним.
                () -> assertEquals(1, entity.getQuestions().size()),
                () -> assertSame(
                        oldSessionQuestion,
                        entity.getQuestions().get(0)
                ),
                () -> assertSame(
                        oldQuestion,
                        entity.getQuestions().get(0).getQuestion()
                )
        );
    }

    @DisplayName("updateEntity: Проверка null для entity")
    @Test
    void updateEntityThrowsExceptionWhenSessionIsNull() {
        QuizSession session = new QuizSession(
                10,
                12345L,
                createFinishedQuiz(),
                LocalDateTime.now()
        );

        assertThrows(
                NullPointerException.class,
                () -> mapper.updateEntity(session, null)
        );
    }

    @DisplayName("updateEntity: Проверка null для session")
    @Test
    void updateEntityThrowsExceptionWhenSessionArgumentIsNull() {
        UserEntity user = new UserEntity(12345L);

        QuizSessionEntity entity = new QuizSessionEntity(
                10L,
                user,
                LocalDateTime.now()
        );

        assertThrows(
                NullPointerException.class,
                () -> mapper.updateEntity(null, entity)
        );
    }

    @DisplayName("updateEntity: Несовпадающий ID вызывает исключение")
    @Test
    void updateEntityThrowsExceptionWhenIdsDoNotMatch() {
        UserEntity user = new UserEntity(12345L);

        QuizSessionEntity entity = new QuizSessionEntity(
                20L,
                user,
                LocalDateTime.now()
        );

        QuizSession session = new QuizSession(
                10,
                12345L,
                createFinishedQuiz(),
                LocalDateTime.now()
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> mapper.updateEntity(session, entity)
        );
    }

    @DisplayName("updateEntity: id сущности = null")
    @Test
    void updateEntityThrowsExceptionWhenEntityIdIsNull()
            throws Exception {

        UserEntity user = new UserEntity(12345L);

        QuizSessionEntity entity = new QuizSessionEntity(
                10L,
                user,
                LocalDateTime.now()
        );

        setField(entity, "id", null);

        QuizSession session = new QuizSession(
                10,
                12345L,
                createFinishedQuiz(),
                LocalDateTime.now()
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> mapper.updateEntity(session, entity)
        );
    }

    // Вспомогательные методы

    private static Question createQuestion(int id, String text) {
        return new Question(
                id,
                text,
                List.of("Correct answer", "Wrong answer"),
                Set.of(0)
        );
    }

    private static QuestionEntity createQuestionEntity(
            int id,
            String text
    ) throws Exception {

        QuestionEntity entity = new QuestionEntity(text);

        setField(entity, "id", id);

        entity.addAnswer(0, "Correct answer", true);
        entity.addAnswer(1, "Wrong answer", false);

        return entity;
    }

    private static Quiz createFinishedQuiz() {
        Quiz quiz = new Quiz(
                List.of(
                        createQuestion(1, "First question"),
                        createQuestion(2, "Second question")
                )
        );

        quiz.start();
        quiz.submitAnswer(Set.of(0));
        quiz.nextQuestion();
        quiz.finish();

        return quiz;
    }

    private static void setField(
            Object target,
            String fieldName,
            Object value
    ) throws Exception {

        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
