package best_quizbot.infrastructure.persistence.repository;

import best_quizbot.application.user.dto.QuizSession;
import best_quizbot.application.port.QuizRepository;
import best_quizbot.domain.Question;
import best_quizbot.domain.QuizStatus;

import best_quizbot.infrastructure.persistence.entity.QuestionEntity;
import best_quizbot.infrastructure.persistence.entity.QuizSessionEntity;
import best_quizbot.infrastructure.persistence.entity.UserEntity;

import best_quizbot.infrastructure.persistence.mapper.QuizSessionMapper;

import best_quizbot.infrastructure.persistence.repository.springdata.SpringDataQuestionRepository;
import best_quizbot.infrastructure.persistence.repository.springdata.SpringDataQuizRepository;
import best_quizbot.infrastructure.persistence.repository.springdata.SpringDataUserRepository;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Primary
@Repository
public class JpaQuizRepository implements QuizRepository {

    private final SpringDataQuizRepository springDataQuizRepo;
    private final SpringDataUserRepository springDataUserRepo;
    private final SpringDataQuestionRepository springDataQuestionRepo;
    private final QuizSessionMapper quizSessionMapper;

    public JpaQuizRepository(
            SpringDataQuizRepository springDataQuizRepo,
            SpringDataUserRepository springDataUserRepo,
            SpringDataQuestionRepository springDataQuestionRepo,
            QuizSessionMapper quizSessionMapper
    ) {
        this.springDataQuizRepo = springDataQuizRepo;
        this.springDataUserRepo = springDataUserRepo;
        this.springDataQuestionRepo = springDataQuestionRepo;
        this.quizSessionMapper = quizSessionMapper;
    }

    /**
     * Сохраняет новую квиз-сессию в БД
     *
     * @throws NullPointerException если quizSession или user равны null;
     *                              если какой-либо из входных параметров
     *                               replaceSessionQuestions или updateEntity равен null;
     *                              если в объекте session отсутствует вопрос
     *                               с одним из указанных идентификаторов
     * @throws IllegalArgumentException если не удалось создать entity с переданными параметрами
     * @throws NoSuchElementException если user или question не существуют
     * @throws IllegalStateException если сессия с этим ИД уже существует
     */
    @Override
    @Transactional
    public void saveQuizSession(QuizSession quizSession) {
        if (quizSession == null) {
            throw new NullPointerException(
                    "Quiz session cannot be null"
            );
        }

        if (springDataQuizRepo.existsById(
                (long) quizSession.sessionId()
        )) {
            throw new IllegalStateException(
                    "Quiz session already exists"
            );
        }

        UserEntity user = springDataUserRepo
                .findByTelegramId(quizSession.telegramId())
                .orElseThrow(() -> new NoSuchElementException(
                        "User not found: " + quizSession.telegramId()
                ));

        Function<Integer, QuestionEntity> questionResolver =
                createQuestionResolver(quizSession);

        QuizSessionEntity entity = quizSessionMapper.toEntity(
                quizSession,
                user,
                questionResolver
        );

        springDataQuizRepo.save(entity);
    }

    /**
     * Обновляет существующую квиз-сессию в БД
     *
     * @throws NullPointerException если quizSessionMapper получил null на вход;
     *                              если quizSessionMapper получил сессию с quiz == null
     * @throws IllegalArgumentException если quizSession == null;
     *                                  если id сессии  не совпадает с id сущности сессии;
     *                                  если id сущности сессии равен null
     * @throws NoSuchElementException если сессия не существует
     * @throws IllegalStateException если сессия принадлежит другому юзеру
     */
    @Override
    @Transactional
    public void updateQuizSession(QuizSession quizSession) {
        if (quizSession == null) {
            throw new IllegalArgumentException(
                    "Quiz session cannot be null"
            );
        }

        QuizSessionEntity entity = springDataQuizRepo
                .findById((long) quizSession.sessionId())
                .orElseThrow(() -> new NoSuchElementException(
                        "Quiz session not found: "
                                + quizSession.sessionId()
                ));

        if (entity.getUser().getTelegram_id()
                != quizSession.telegramId()) {
            throw new IllegalStateException(
                    "Quiz session does not belong to this user"
            );
        }

        quizSessionMapper.updateEntity(quizSession, entity);

        springDataQuizRepo.save(entity);
    }

    /**
     * Возвращает активную сессию юзера
     *
     * Optional.empty(), если у юзера нет активной сессии
     *
     * @throws NullPointerException если quizSessionMapper получил null на вход
     * @throws IllegalArgumentException если telegramId <= 0;
     *                                  если данные какого-то из вопросов в сессии не соответствуют
     *                                  ограничениям доменной модели Question
     */
    @Override
    @Transactional(readOnly = true)
    public Optional<QuizSession> findQuizSessionByTelegramId(
            long telegramId
    ) {
        if (telegramId <= 0) {
            throw new IllegalArgumentException(
                    "Telegram id must be positive"
            );
        }

        return springDataQuizRepo
                .findActiveSession(telegramId, getActiveStatuses())
                .map(quizSessionMapper::toDomain);
    }

    /**
     * Загружает все вопросы, нужные для сессии и создает resolver
     * который возвращает QuestionEntity по его доменному ИД.
     */
    private Function<Integer, QuestionEntity> createQuestionResolver(
            QuizSession quizSession
    ) {
        List<Long> questionIds = quizSession.quiz()
                .getQuestions()
                .stream()
                .map(Question::id)
                .map(Long::valueOf)
                .toList();

        Map<Integer, QuestionEntity> questionsById =
                springDataQuestionRepo.findAllById(questionIds)
                        .stream()
                        .collect(Collectors.toMap(
                                QuestionEntity::getId,
                                Function.identity()
                        ));

        return questionId -> {
            QuestionEntity entity =
                    questionsById.get((int) questionId);

            if (entity == null) {
                throw new NoSuchElementException(
                        "Question not found: " + questionId
                );
            }

            return entity;
        };
    }

    /**
     * Возвращает статусы, которые отвечают незаконченным сессиям
     */
    private Collection<QuizStatus> getActiveStatuses() {
        return List.of(
                QuizStatus.NOT_STARTED,
                QuizStatus.IN_PROGRESS
        );
    }
}