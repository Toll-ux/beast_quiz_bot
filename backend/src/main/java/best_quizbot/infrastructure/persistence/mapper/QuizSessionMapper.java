package best_quizbot.infrastructure.persistence.mapper;

import org.springframework.stereotype.Component;

import best_quizbot.infrastructure.persistence.entity.QuestionEntity;
import best_quizbot.infrastructure.persistence.entity.UserEntity;
import best_quizbot.infrastructure.persistence.entity.QuizSessionEntity;

import best_quizbot.application.QuizSession;

import java.util.Objects;
import java.util.function.Function;


/**
 * QuizSessionMapper - маппер для связи QuizSession - QuizSessionEntity
 */
@Component
public class QuizSessionMapper {

    private final QuizMapper quizMapper;

    public QuizSessionMapper(QuizMapper quizMapper) {
        this.quizMapper = Objects.requireNonNull(quizMapper);
    }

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