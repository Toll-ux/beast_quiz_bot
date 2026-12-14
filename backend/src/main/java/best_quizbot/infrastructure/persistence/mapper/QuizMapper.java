package best_quizbot.infrastructure.persistence.mapper;

import best_quizbot.domain.Quiz;
import best_quizbot.domain.Question;

import best_quizbot.infrastructure.persistence.entity.QuizSessionEntity;
import best_quizbot.infrastructure.persistence.entity.QuizSessionQuestionEntity;
import best_quizbot.infrastructure.persistence.entity.QuestionEntity;
import org.springframework.stereotype.Component;


import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;


/**
 * QuizMapper - маппер для связи Quiz - QuizSessionEntity
 */
@Component
public class QuizMapper {

    private final QuestionMapper questionMapper;

    public QuizMapper(QuestionMapper questionMapper) {
        this.questionMapper =
                Objects.requireNonNull(questionMapper);
    }

    /** Преобразует сущность игровой сессии из базы данных (QuizSessionEntity)
     * в доменный объект Quiz.
     *
     * @param entity - сущность QuizSessionEntity, из которой берутся данные для Quiz
     * @return Quiz - доменный объект
     * @throws NullPointerException если entity == null
     * @throws IllegalArgumentException если данные какого-то из вопросов не соответствуют
     *                                  ограничениям доменной модели Question
     */
    public Quiz toDomain(QuizSessionEntity entity) {
        Objects.requireNonNull(entity, "entity cannot be null");

        List<Question> questions = entity.getQuestions()
                .stream()
                .sorted(Comparator.comparingInt(
                        QuizSessionQuestionEntity::getPosition
                ))
                .map(QuizSessionQuestionEntity::getQuestion)
                .map(questionMapper::toDomain)
                .toList();

        return Quiz.restore(
                questions,
                entity.getCurrent_question_position(),
                entity.getScore(),
                entity.getStatus()
        );
    }

    /**
     * Обновляет состояние сохраненной квиз-сессии
     *
     * Этот метод намеренно не меняет набор вопросов в квизе
     * Используем replaceSessionQuestions если хотим заменить или заново создать квиз-сессию.
     * @throws NullPointerException если какой-либо из входных параметров равен null
     */
    public void updateEntity(Quiz quiz, QuizSessionEntity entity) {
        Objects.requireNonNull(quiz, "quiz cannot be null");
        Objects.requireNonNull(entity, "entity cannot be null");

        entity.setScore(quiz.getScore());
        entity.setStatus(quiz.getStatus());
        entity.setCurrent_question_position(
                quiz.getCurrentQuestionIndex()
        );
    }

    /**
     * Строит заново набор вопросов сессии как в доменном квизе.
     *
     * Внимание: если session уже персистентна и у неё уже есть вопросы с теми же парами
     * (session_id, question_id), что будут добавлены заново (например, перезапуск квиза
     * с тем же набором вопросов), вызывающий код обязан сохранить (flush) удаление старых
     * вопросов — через {@link #clearSessionQuestions} — и затем отсоединить/перечитать
     * сущность, прежде чем добавлять новые через {@link #applySessionQuestions}. Иначе
     * Hibernate увидит новый объект с тем же составным @EmbeddedId, что ещё не удалённый
     * из identity map старый, и бросит NonUniqueObjectException.
     * Этот метод вызывает оба шага подряд без такой защиты и годится только для сессии,
     * которая ещё не была сохранена (свежепостроенная, с пустым списком вопросов).
     *
     * @param questionResolver функция, возвращающая QuestionEntity из БД по переданному ИД вопроса.
     * @throws NullPointerException если какой-либо из входных параметров равен null;
     *                              если какой-либо из вопросов с нужным id
     *                               не существует в questions объекта session
     * @throws IllegalArgumentException если не удалось создать какой-то из вопросов сессии;
     *                                  если был возвращен вопрос с несовпадающим id
     */
    public void replaceSessionQuestions(
            Quiz quiz,
            QuizSessionEntity session,
            Function<Integer, QuestionEntity> questionResolver
    ) {
        Objects.requireNonNull(quiz, "quiz cannot be null");
        Objects.requireNonNull(session, "session cannot be null");
        Objects.requireNonNull(
                questionResolver,
                "questionResolver cannot be null"
        );

        clearSessionQuestions(session);
        applySessionQuestions(session, quiz, questionResolver);
    }

    /** Удаляет все текущие вопросы сессии (готовит её к {@link #applySessionQuestions}).*/
    public void clearSessionQuestions(QuizSessionEntity session) {
        // Keep the existing Hibernate-managed collection.
        session.getQuestions().clear();
    }

    /** Добавляет вопросы сессии по списку вопросов доменного квиза.*/
    public void applySessionQuestions(
            QuizSessionEntity session,
            Quiz quiz,
            Function<Integer, QuestionEntity> questionResolver
    ) {
        List<Question> questions = quiz.getQuestions();

        for (int position = 0; position < questions.size(); position++) {
            Question question = questions.get(position);

            QuestionEntity questionEntity =
                    Objects.requireNonNull(
                            questionResolver.apply(question.id()),
                            "No QuestionEntity found for id " + question.id()
                    );

            if (!Objects.equals(
                    Math.toIntExact(questionEntity.getId()),
                    question.id()
            )) {
                throw new IllegalArgumentException(
                        "Question resolver returned an entity with the wrong ID"
                );
            }

            QuizSessionQuestionEntity sessionQuestion =
                    new QuizSessionQuestionEntity(
                            session,
                            questionEntity,
                            position
                    );

            session.getQuestions().add(sessionQuestion);
        }
    }
}