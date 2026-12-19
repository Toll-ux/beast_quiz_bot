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

import java.time.LocalDateTime;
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


    @DisplayName("Поиск случайных вопросов исключает архивные вопросы")
    @Test
    void findRandomQuestions_excludesArchivedQuestions(){
        long archivedId = archiveOneQuestion();

        /// Запрашиваем заведомо больше, чем осталось активных - архивный обязан не попасть
        List<Question> result = repository.findRandomQuestions(AVAILABLE_QUESTIONS);

        assertTrue(result.stream().noneMatch(q -> q.id() == archivedId));
        assertEquals(AVAILABLE_QUESTIONS - 1, result.size());
    }

    @DisplayName("При наличии архивных элементов функция поиска случайных вопросов возвращает меньшее их количество")
    @Test
    void findRandomQuestions_returnsFewerWhenSomeArchived(){
        archiveOneQuestion();
        archiveOneQuestion();

        List<Question> result = repository.findRandomQuestions(AVAILABLE_QUESTIONS);

        assertEquals(AVAILABLE_QUESTIONS - 2, result.size());
    }

    @DisplayName("получить количество доступных вопросов, исключая архивированные вопросы")
    @Test
    void getCountOfAvailableQuestions_excludesArchivedQuestions(){
        assertEquals(AVAILABLE_QUESTIONS, repository.getCountOfAvailableQuestions());

        archiveOneQuestion();

        assertEquals(AVAILABLE_QUESTIONS - 1, repository.getCountOfAvailableQuestions());
        /// Строка осталась в БД - архивация не удаление
        assertEquals(AVAILABLE_QUESTIONS, springDataRepo.count());
    }

    @DisplayName("Метод getCountOfAvailableQuestions возвращает ноль, если все вопросы архивированы.")
    @Test
    void getCountOfAvailableQuestions_returnsZeroWhenAllQuestionsArchived(){
        springDataRepo.findAll().forEach(question -> {
            question.archive(LocalDateTime.of(2026, 1, 1, 0, 0));
            springDataRepo.save(question);
        });
        entityManager.flush();

        assertEquals(0, repository.getCountOfAvailableQuestions());
        assertTrue(repository.findRandomQuestions(AVAILABLE_QUESTIONS).isEmpty());
    }

    /**
     * Архивирует первый попавшийся ещё активный вопрос.
     *
     * @return id архивированного вопроса
     */
    private long archiveOneQuestion() {
        QuestionEntity toArchive = springDataRepo.findAll().stream()
                .filter(question -> !question.isArchived())
                .findFirst()
                .orElseThrow();

        toArchive.archive(LocalDateTime.of(2026, 1, 1, 0, 0));
        springDataRepo.save(toArchive);
        entityManager.flush();

        return toArchive.getId();
    }
}
