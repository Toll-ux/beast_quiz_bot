package best_quizbot.infrastructure.persistence.repository;

import best_quizbot.application.port.QuestionRepository;
import best_quizbot.domain.Question;
import best_quizbot.infrastructure.persistence.mapper.QuestionMapper;
import best_quizbot.infrastructure.persistence.repository.springdata.SpringDataQuestionRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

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
        // TODO: получить случайные вопросы из БД, которые не повторяются в рамках одного квиза.
        //  Если запрошено больше вопросов, чем есть в БД, то выбросить IllegalArgumentException
        throw new UnsupportedOperationException("Not implemented yet");
    }

}
