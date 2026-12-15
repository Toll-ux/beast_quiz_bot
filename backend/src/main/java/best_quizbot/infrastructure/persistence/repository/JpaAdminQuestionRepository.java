package best_quizbot.infrastructure.persistence.repository;

import best_quizbot.application.port.AdminQuestionRepository;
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
    public void deleteQuestion(long questionId) throws IllegalArgumentException{
        QuestionEntity questionEntity = springDataRepo.findById(questionId)
                .orElseThrow(() -> new IllegalArgumentException("Question not found with id: " + questionId));
        questionEntity.archive(LocalDateTime.now(clock));
        springDataRepo.save(questionEntity);
    }

    /**
     * Возвращает вопрос по указанному идентификатору, если он существует и не находится в архиве.
     *
     * @param questionId идентификатор вопроса
     * @return найденный вопрос или null, если вопрос архивирован
     * @throws IllegalArgumentException если вопрос с указанным идентификатором не найден
     */
    @Override
    public Question getQuestion(long questionId) throws IllegalArgumentException{
        QuestionEntity questionEntity = springDataRepo.findById(questionId)
                .orElseThrow(() -> new IllegalArgumentException("Question not found with id: " + questionId));
        if (questionEntity.isArchived()) {
            return null;
        }
        return questionMapper.toDomain(questionEntity);
    }

    /**
     * Возвращает список всех неархивированных вопросов.
     *
     * @return список доменных моделей вопросов, не находящихся в архиве
     */
    @Override
    public List<Question> getAllQuestions(){
        return springDataRepo.findAll().stream()
                .filter(question -> !question.isArchived())
                .map(questionMapper::toDomain)
                .collect(Collectors.toList());
    }
}

