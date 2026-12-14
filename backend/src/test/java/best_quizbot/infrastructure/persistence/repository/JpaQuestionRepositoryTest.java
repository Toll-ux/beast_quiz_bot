package best_quizbot.infrastructure.persistence.repository;

import best_quizbot.domain.Question;
import best_quizbot.infrastructure.persistence.entity.QuestionEntity;
import best_quizbot.infrastructure.persistence.mapper.QuestionMapper;
import best_quizbot.infrastructure.persistence.repository.springdata.SpringDataQuestionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class JpaQuestionRepositoryTest {

    private static final int AVAILABLE_QUESTIONS = 5;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private SpringDataQuestionRepository springDataRepo;

    private JpaQuestionRepository repository;

    @BeforeEach
    void setUp() {
        springDataRepo.deleteAll();
        repository = new JpaQuestionRepository(springDataRepo, new QuestionMapper());

        for (int i = 0; i < AVAILABLE_QUESTIONS; i++) {
            QuestionEntity question = new QuestionEntity("Question " + i);
            question.addAnswer(0, "Answer A", true);
            question.addAnswer(1, "Answer B", false);
            entityManager.persist(question);
        }
        entityManager.flush();
    }

    @DisplayName("Получение необходимого количества вопросов")
    @Test
    void returnsRequestedNumberOfQuestions() {
        List<Question> result = repository.findRandomQuestions(3);
        assertEquals(3, result.size());
    }

    @DisplayName("Получение всех доступных вопросов, если запрошено больше, чем есть")
    @Test
    void returnsAllAvailableQuestionsWhenMoreRequestedThanExist() {
        List<Question> result = repository.findRandomQuestions(AVAILABLE_QUESTIONS + 100);
        assertEquals(AVAILABLE_QUESTIONS, result.size());
    }

    @DisplayName("Ошибка при запросе нулевого количества вопросов")
    @Test
    void throwsWhenRequestedCountIsZero() {
        assertThrows(IllegalArgumentException.class, () -> repository.findRandomQuestions(0));
    }

    @DisplayName("Ошибка при запросе отрицательного количества вопросов")
    @Test
    void throwsWhenRequestedCountIsNegative() {
        assertThrows(IllegalArgumentException.class, () -> repository.findRandomQuestions(-1));
    }

    @DisplayName("Полученные вопросы не повторяются")
    @Test
    void returnedQuestionsHaveNoDuplicates() {
        List<Question> result = repository.findRandomQuestions(AVAILABLE_QUESTIONS);

        Set<Integer> ids = new HashSet<>();
        for (Question question : result) {
            assertTrue(ids.add(question.id()), "Duplicate question id found: " + question.id());
        }
        assertEquals(AVAILABLE_QUESTIONS, ids.size());
    }

    @DisplayName("Получено правильное количество вопросов из метода getCountOfAvailableQuestions")
    @Test
    void getCountOfAvailableQuestionsReturnsRequestedNumberOfQuestions() {
        assertEquals(repository.findRandomQuestions(AVAILABLE_QUESTIONS).size(), repository.getCountOfAvailableQuestions());
    }
}
