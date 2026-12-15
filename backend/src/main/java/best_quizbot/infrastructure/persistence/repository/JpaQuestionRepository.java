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


    public JpaQuestionRepository(SpringDataQuestionRepository springDataRepo,
                                 QuestionMapper questionMapper) {
        this.springDataRepo = springDataRepo;
        this.questionMapper = questionMapper;
    }

    /** Возвращает список случайно выбранных вопросов из базы данных.
     *
     * @param questionsCount - количество вопросов, которые нужно выбрать.
     * @return List<Question> - список случайно выбранных вопросов без повторений
     *                          (в рамках 1 квиза)
     * @throws IllegalArgumentException если данные какого-то из элементов не соответствуют
     *                                  ограничениям доменной модели Question;
     *                                  если запрошенное количество вопросов не положительное
     */
    @Override
    public List<Question> findRandomQuestions(int questionsCount){
        if (questionsCount <= 0) {
            throw new IllegalArgumentException("QuestionCount must be positive");
        }
        return questionMapper.toDomainList(springDataRepo.findQuestionsUnique(questionsCount));
    }

    /**
     * @return количество вопросов в базе данных, доступных для квиза
     */
    @Override
    public int getCountOfAvailableQuestions() {
        return Math.toIntExact(springDataRepo.countByArchivedAtIsNull());
    }
}
