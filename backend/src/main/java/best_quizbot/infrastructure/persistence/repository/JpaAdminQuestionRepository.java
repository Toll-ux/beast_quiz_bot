package best_quizbot.infrastructure.persistence.repository;

import best_quizbot.application.port.AdminQuestionRepository;
import best_quizbot.application.port.AdminQuestionView;
import best_quizbot.domain.Question;
import best_quizbot.infrastructure.persistence.entity.QuestionEntity;
import best_quizbot.infrastructure.persistence.mapper.QuestionMapper;
import best_quizbot.infrastructure.persistence.repository.springdata.SpringDataQuestionRepository;
import jakarta.persistence.EntityManager;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;


/**JPA-реализация {@link AdminQuestionRepository} поверх {@link SpringDataQuestionRepository} —
 * та же таблица questions, что и у обычного (не-админского) QuestionRepository.*/
@Primary
@Repository
public class JpaAdminQuestionRepository implements AdminQuestionRepository {

    private final SpringDataQuestionRepository springDataRepo;
    private final QuestionMapper questionMapper;
    private final EntityManager entityManager;
    private final Clock clock;

    public JpaAdminQuestionRepository(
            SpringDataQuestionRepository springDataRepo,
            QuestionMapper questionMapper,
            EntityManager entityManager,
            Clock clock) {
        this.springDataRepo = springDataRepo;
        this.questionMapper = questionMapper;
        this.entityManager = entityManager;
        this.clock = clock;
    }


    @Override
    public void createQuestion(Question question) throws IllegalArgumentException{
        if (question == null)
            throw new IllegalArgumentException("Question cannot be null");
        QuestionEntity questionEntity = questionMapper.toEntity(question);
        springDataRepo.save(questionEntity);
    }

    @Override
    public void updateQuestion(Question question) throws IllegalArgumentException{
        if (question == null)
            throw new IllegalArgumentException("Question cannot be null");
        QuestionEntity questionEntity = springDataRepo.findById((long) question.id())
                .orElseThrow(() -> new IllegalArgumentException("Question not found with id: " + question.id()));

        questionEntity.setText(question.text());
        questionMapper.clearAnswers(questionEntity);
        springDataRepo.saveAndFlush(questionEntity);

        entityManager.detach(questionEntity);
        QuestionEntity freshEntity = springDataRepo.findById((long) question.id())
                .orElseThrow(() -> new IllegalArgumentException("Question not found with id: " + question.id()));

        questionMapper.applyAnswers(freshEntity, question);
        springDataRepo.save(freshEntity);
    }

    /**
     * Архивирует вопрос вместо физического удаления: строка остаётся в БД,
     * поэтому ссылки из quiz_session_questions не рвутся и идущие квизы не ломаются,
     * а история завершённых сохраняется. В выдачу квиза архивные вопросы не попадают
     * (см. findQuestionsUnique и countByArchivedAtIsNull).
     *
     * @throws IllegalArgumentException если вопроса с таким id нет
     */
    @Override
    public void archiveQuestion(long questionId) throws IllegalArgumentException{
        QuestionEntity questionEntity = springDataRepo.findById(questionId)
                .orElseThrow(() -> new IllegalArgumentException("Question not found with id: " + questionId));
        questionEntity.archive(LocalDateTime.now(clock));
        springDataRepo.save(questionEntity);
    }

    /**
     * Возвращает вопрос из архива — операция, обратная {@link #archiveQuestion(long)}.
     * Вопрос снова начинает попадать в выдачу квиза. Для активного вопроса вызов
     * ничего не меняет.
     *
     * @param questionId id вопроса, который нужно восстановить
     * @throws IllegalArgumentException если вопроса с таким id нет
     */
    @Override
    public void restoreQuestion(long questionId) throws IllegalArgumentException {
        QuestionEntity questionEntity = springDataRepo.findById(questionId)
                .orElseThrow(() -> new IllegalArgumentException("Question not found with id: " + questionId));
        questionEntity.restore();
        springDataRepo.save(questionEntity);
    }

    /**
     * Возвращает вопрос по идентификатору вместе с его статусом архивации.
     * Архивные вопросы не скрываются: админ должен их видеть, чтобы восстановить.
     * Из выдачи квиза они исключаются отдельно, в запросе выборки.
     *
     * @param questionId идентификатор вопроса
     * @return вопрос вместе с временем архивации (null в поле archivedAt, если вопрос активен)
     * @throws IllegalArgumentException если вопрос с указанным идентификатором не найден
     */
    @Override
    public AdminQuestionView getQuestion(long questionId) throws IllegalArgumentException{
        QuestionEntity questionEntity = springDataRepo.findById(questionId)
                .orElseThrow(() -> new IllegalArgumentException("Question not found with id: " + questionId));
        return questionMapper.toAdminQuestionView(questionEntity);
    }

    /**
     * Возвращает все вопросы — и активные, и архивные — каждый со своим статусом архивации.
     * Фильтрация архивных происходит только на стороне квиза, админу нужен полный список.
     *
     * @return список вопросов вместе с временем архивации у каждого
     */
    @Override
    public List<AdminQuestionView> getAllQuestions(){
        return springDataRepo.findAll().stream()
                .map(questionMapper::toAdminQuestionView)
                .collect(Collectors.toList());
    }
}

