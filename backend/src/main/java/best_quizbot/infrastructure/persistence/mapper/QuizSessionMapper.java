package best_quizbot.infrastructure.persistence.mapper;

import org.springframework.stereotype.Component;

import best_quizbot.infrastructure.persistence.entity.QuestionEntity;
import best_quizbot.infrastructure.persistence.entity.UserEntity;
import best_quizbot.infrastructure.persistence.entity.QuizSessionEntity;

import best_quizbot.application.user.dto.QuizSession;

import java.util.Objects;
import java.util.function.Function;


/**
 * QuizSessionMapper - маппер для связи QuizSession - QuizSessionEntity
 */
@Component
public class QuizSessionMapper {

    private final QuizMapper quizMapper;

    /** Конструктор для создания нового объекта `QuizSessionMapper` c указанным QuizMapper.
     *
     * @param quizMapper - маппер для преобразования объектов Quiz
     * @throws NullPointerException если quizMapper == null
     */
    public QuizSessionMapper(QuizMapper quizMapper) {
        this.quizMapper = Objects.requireNonNull(quizMapper);
    }

    /** Преобразует сущность игровой сессии из базы данных (QuizSessionEntity)
     * в доменный объект QuizSession.
     *
     * @param entity - сущность QuizSessionEntity
     * @return QuizSession - доменный объект
     * @throws NullPointerException если entity == null
     * @throws IllegalArgumentException если данные какого-то из вопросов в entity
     *                                  не соответствуют ограничениям доменной модели Question
     */
    public QuizSession toDomain(QuizSessionEntity entity) {
        Objects.requireNonNull(entity, "entity cannot be null");

        return new QuizSession(
                Math.toIntExact(entity.getId()),
                entity.getUser().getTelegram_id(),
                quizMapper.toDomain(entity),
                entity.getStarted_at()
        );
    }

    /**
     * toEntity - перевод из доменной сущности в persistence
     * @param session - сессия
     * @param user - сущность юзера в persistence
     * @param questionResolver - функция, находящая вопрос в БД по ИД вопроса.
     * @return QuizSessionEntity
     * @throws NullPointerException если session или user равны null;
     *                              если какой-либо из входных параметров
     *                               replaceSessionQuestions или updateEntity равен null;
     *                              если в объекте session отсутствует вопрос
     *                               с одним из указанных идентификаторов;
     * @throws IllegalArgumentException если не удалось создать entity с переданными параметрами;
     *                                  если не удалось создать одну из сущностей вопросов сессии;
     *                                  если в replaceSessionQuestions был возвращен
     *                                   вопрос с несовпадающим id
     */
    public QuizSessionEntity toEntity(
            QuizSession session,
            UserEntity user,
            Function<Integer, QuestionEntity> questionResolver
    ) {
        Objects.requireNonNull(session, "session cannot be null");
        Objects.requireNonNull(user, "user cannot be null");

        QuizSessionEntity entity = new QuizSessionEntity(
                (long) session.sessionId(),
                user,
                session.startDateTime()
        );

        quizMapper.updateEntity(session.quiz(), entity);

        quizMapper.replaceSessionQuestions(
                session.quiz(),
                entity,
                questionResolver
        );

        return entity;
    }

    /**
     * Обновляет существующую сохраненную квиз-сессию
     * user, session_id и start_at считаются неизменяемыми
     * @throws NullPointerException если session, entity или session.quiz() равны null
     * @throws IllegalArgumentException если id session не совпадает с id entity;
     *                                  если entity.getId() == null
     */
    public void updateEntity(
            QuizSession session,
            QuizSessionEntity entity
    ) {
        Objects.requireNonNull(session, "session cannot be null");
        Objects.requireNonNull(entity, "entity cannot be null");

        if (entity.getId() == null
                || entity.getId() != session.sessionId()) {
            throw new IllegalArgumentException(
                    "Session ID does not match"
            );
        }

        quizMapper.updateEntity(session.quiz(), entity);
    }
}