package best_quizbot.infrastructure.persistence.repository;

import best_quizbot.application.port.AdminQuestionRepository;
import best_quizbot.domain.Question;
import best_quizbot.infrastructure.persistence.entity.QuestionEntity;
import best_quizbot.infrastructure.persistence.mapper.QuestionMapper;
import best_quizbot.infrastructure.persistence.repository.springdata.SpringDataQuestionRepository;
import jakarta.persistence.EntityManager;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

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


    public JpaAdminQuestionRepository(
            SpringDataQuestionRepository springDataRepo,
            QuestionMapper questionMapper,
            EntityManager entityManager) {
        this.springDataRepo = springDataRepo;
        this.questionMapper = questionMapper;
        this.entityManager = entityManager;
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

    @Override
    public void deleteQuestion(long questionId) throws IllegalArgumentException{
        if (!springDataRepo.existsById(questionId))
            throw new IllegalArgumentException("Question not found with id: " + questionId);
        springDataRepo.deleteById(questionId);
    }


    @Override
    public Question getQuestion(long questionId) throws IllegalArgumentException{
        QuestionEntity questionEntity = springDataRepo.findById(questionId)
                .orElseThrow(() -> new IllegalArgumentException("Question not found with id: " + questionId));
        return questionMapper.toDomain(questionEntity);
    }

    @Override
    public List<Question> getAllQuestions(){
        return springDataRepo.findAll().stream()
                .map(questionMapper::toDomain)
                .collect(Collectors.toList());
    }
}

