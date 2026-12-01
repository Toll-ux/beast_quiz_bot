package best_quizbot.infrastructure.persistence.repository;

import best_quizbot.application.port.QuestionRepository;
import best_quizbot.domain.Question;
import best_quizbot.infrastructure.persistence.mapper.QuestionMapper;
import best_quizbot.infrastructure.persistence.repository.springdata.SpringDataQuestionRepository;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

import java.util.List;

@Primary
@Repository
public class JpaQuestionRepository implements QuestionRepository {

    private final SpringDataQuestionRepository springDataRepo;
    private final QuestionMapper questionMapper;


    public JpaQuestionRepository(SpringDataQuestionRepository springDataRepo, QuestionMapper questionMapper) {
        this.springDataRepo = springDataRepo;
        this.questionMapper = questionMapper;
    }

    @Override
    public List<Question> findRandomQuestions(int questionsCount){
        if (questionsCount <= 0) {
            throw new IllegalArgumentException("QuestionCount must be positive");
        }
        return questionMapper.toDomainList(springDataRepo.findQuestionsUnique(questionsCount));
    }

}
