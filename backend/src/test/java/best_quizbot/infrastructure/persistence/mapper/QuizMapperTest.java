package best_quizbot.infrastructure.persistence.mapper;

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

import static org.junit.jupiter.api.Assertions.*;

class QuizMapperTest {

    private QuizMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new QuizMapper(new QuestionMapper());
    }

    @DisplayName("Конструктор выбрасывает исключение, если questionMapper == null")
    @Test
    void constructorWithNullQuestionMapperThrows() {
        assertThrows(NullPointerException.class, () -> new QuizMapper(null));
    }

    // toDomain()

    @DisplayName("toDomain сортирует вопросы по position и переносит score/status/currentQuestionIndex")
    @Test
    void toDomainMapsFieldsAndSortsQuestionsByPosition() throws Exception {
        UserEntity user = new UserEntity(12345L);
        QuizSessionEntity entity = new QuizSessionEntity(1L, user, LocalDateTime.now());

        QuestionEntity second = createQuestionEntity(2, "Second question");
        QuestionEntity first = createQuestionEntity(1, "First question");

        // Добавляем вопросы намеренно не по порядку.
        entity.getQuestions().add(new QuizSessionQuestionEntity(entity, second, 1));
        entity.getQuestions().add(new QuizSessionQuestionEntity(entity, first, 0));

        entity.setStatus(QuizStatus.FINISHED);
        entity.setScore(20);
        entity.setCurrent_question_position(1);

        Quiz quiz = mapper.toDomain(entity);

        assertEquals(QuizStatus.FINISHED, quiz.getStatus());
        assertEquals(20, quiz.getScore());
        assertEquals(1, quiz.getCurrentQuestionIndex());
        assertEquals(
                List.of(1, 2),
                quiz.getQuestions().stream().map(Question::id).toList()
        );
    }

    @DisplayName("toDomain выбрасывает исключение, если entity == null")
    @Test
    void toDomainWithNullEntityThrows() {
        assertThrows(NullPointerException.class, () -> mapper.toDomain(null));
    }

    // updateEntity()

    @DisplayName("updateEntity переносит score/status/currentQuestionIndex, не трогая набор вопросов")
    @Test
    void updateEntityUpdatesScoreStatusAndPosition() throws Exception {
        UserEntity user = new UserEntity(12345L);
        QuizSessionEntity entity = new QuizSessionEntity(1L, user, LocalDateTime.now());

        QuestionEntity question = createQuestionEntity(1, "Question");
        QuizSessionQuestionEntity sessionQuestion = new QuizSessionQuestionEntity(entity, question, 0);
        entity.getQuestions().add(sessionQuestion);

        Quiz quiz = createFinishedQuiz();

        mapper.updateEntity(quiz, entity);

        assertEquals(quiz.getScore(), entity.getScore());
        assertEquals(quiz.getStatus(), entity.getStatus());
        assertEquals(quiz.getCurrentQuestionIndex(), entity.getCurrent_question_position());
        assertEquals(1, entity.getQuestions().size());
        assertSame(sessionQuestion, entity.getQuestions().get(0));
    }

    @DisplayName("updateEntity выбрасывает исключение, если quiz == null")
    @Test
    void updateEntityWithNullQuizThrows() {
        UserEntity user = new UserEntity(12345L);
        QuizSessionEntity entity = new QuizSessionEntity(1L, user, LocalDateTime.now());

        assertThrows(NullPointerException.class, () -> mapper.updateEntity(null, entity));
    }

    @DisplayName("updateEntity выбрасывает исключение, если entity == null")
    @Test
    void updateEntityWithNullEntityThrows() {
        Quiz quiz = createFinishedQuiz();

        assertThrows(NullPointerException.class, () -> mapper.updateEntity(quiz, null));
    }

    // replaceSessionQuestions()

    @DisplayName("replaceSessionQuestions строит набор вопросов сессии по данным квиза")
    @Test
    void replaceSessionQuestionsBuildsQuestionsFromQuiz() throws Exception {
        UserEntity user = new UserEntity(12345L);
        QuizSessionEntity entity = new QuizSessionEntity(1L, user, LocalDateTime.now());

        Quiz quiz = new Quiz(List.of(
                createQuestion(1, "First"),
                createQuestion(2, "Second")
        ));

        QuestionEntity firstEntity = createQuestionEntity(1, "First");
        QuestionEntity secondEntity = createQuestionEntity(2, "Second");
        Map<Integer, QuestionEntity> byId = Map.of(1, firstEntity, 2, secondEntity);

        mapper.replaceSessionQuestions(quiz, entity, byId::get);

        assertEquals(2, entity.getQuestions().size());
        assertSame(firstEntity, entity.getQuestions().get(0).getQuestion());
        assertEquals(0, entity.getQuestions().get(0).getPosition());
        assertSame(secondEntity, entity.getQuestions().get(1).getQuestion());
        assertEquals(1, entity.getQuestions().get(1).getPosition());
    }

    @DisplayName("replaceSessionQuestions заменяет уже существующий набор вопросов, а не добавляет к нему")
    @Test
    void replaceSessionQuestionsReplacesExistingQuestions() throws Exception {
        UserEntity user = new UserEntity(12345L);
        QuizSessionEntity entity = new QuizSessionEntity(1L, user, LocalDateTime.now());

        QuestionEntity oldQuestionEntity = createQuestionEntity(99, "Old question");
        QuizSessionQuestionEntity oldSessionQuestion =
                new QuizSessionQuestionEntity(entity, oldQuestionEntity, 0);
        entity.getQuestions().add(oldSessionQuestion);

        Quiz newQuiz = new Quiz(List.of(createQuestion(1, "New question")));
        QuestionEntity newQuestionEntity = createQuestionEntity(1, "New question");

        mapper.replaceSessionQuestions(newQuiz, entity, id -> newQuestionEntity);

        assertEquals(1, entity.getQuestions().size());
        assertSame(newQuestionEntity, entity.getQuestions().get(0).getQuestion());
        assertFalse(entity.getQuestions().contains(oldSessionQuestion));
    }

    @DisplayName("replaceSessionQuestions выбрасывает исключение, если quiz == null")
    @Test
    void replaceSessionQuestionsWithNullQuizThrows() {
        UserEntity user = new UserEntity(12345L);
        QuizSessionEntity entity = new QuizSessionEntity(1L, user, LocalDateTime.now());

        assertThrows(NullPointerException.class,
                () -> mapper.replaceSessionQuestions(null, entity, id -> null));
    }

    @DisplayName("replaceSessionQuestions выбрасывает исключение, если session == null")
    @Test
    void replaceSessionQuestionsWithNullSessionThrows() {
        Quiz quiz = new Quiz(List.of(createQuestion(1, "Question")));

        assertThrows(NullPointerException.class,
                () -> mapper.replaceSessionQuestions(quiz, null, id -> null));
    }

    @DisplayName("replaceSessionQuestions выбрасывает исключение, если questionResolver == null")
    @Test
    void replaceSessionQuestionsWithNullResolverThrows() {
        UserEntity user = new UserEntity(12345L);
        QuizSessionEntity entity = new QuizSessionEntity(1L, user, LocalDateTime.now());
        Quiz quiz = new Quiz(List.of(createQuestion(1, "Question")));

        assertThrows(NullPointerException.class,
                () -> mapper.replaceSessionQuestions(quiz, entity, null));
    }

    @DisplayName("replaceSessionQuestions выбрасывает исключение, если resolver не находит вопрос")
    @Test
    void replaceSessionQuestionsWithMissingQuestionThrows() {
        UserEntity user = new UserEntity(12345L);
        QuizSessionEntity entity = new QuizSessionEntity(1L, user, LocalDateTime.now());
        Quiz quiz = new Quiz(List.of(createQuestion(1, "Question")));

        assertThrows(NullPointerException.class,
                () -> mapper.replaceSessionQuestions(quiz, entity, id -> null));
    }

    @DisplayName("replaceSessionQuestions выбрасывает исключение, если resolver вернул вопрос с неправильным id")
    @Test
    void replaceSessionQuestionsWithWrongIdThrows() throws Exception {
        UserEntity user = new UserEntity(12345L);
        QuizSessionEntity entity = new QuizSessionEntity(1L, user, LocalDateTime.now());
        Quiz quiz = new Quiz(List.of(createQuestion(1, "Question")));

        QuestionEntity wrongQuestion = createQuestionEntity(999, "Wrong question");

        assertThrows(IllegalArgumentException.class,
                () -> mapper.replaceSessionQuestions(quiz, entity, id -> wrongQuestion));
    }

    // Вспомогательные методы

    private Question createQuestion(int id, String text) {
        return new Question(
                id,
                text,
                List.of("Correct answer", "Wrong answer"),
                Set.of(0)
        );
    }

    private QuestionEntity createQuestionEntity(int id, String text) throws Exception {
        QuestionEntity entity = new QuestionEntity(text);
        setField(entity, "id", id);
        entity.addAnswer(0, "Correct answer", true);
        entity.addAnswer(1, "Wrong answer", false);
        return entity;
    }

    private Quiz createFinishedQuiz() {
        Quiz quiz = new Quiz(List.of(
                createQuestion(1, "First question"),
                createQuestion(2, "Second question")
        ));

        quiz.start();
        quiz.submitAnswer(Set.of(0));
        quiz.nextQuestion();
        quiz.finish();

        return quiz;
    }

    private void setField(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
