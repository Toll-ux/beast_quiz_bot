package best_quizbot.infrastructure.persistence.repository;
import best_quizbot.application.port.AdminQuestionView;
import best_quizbot.domain.Question;
import best_quizbot.infrastructure.persistence.mapper.QuestionMapper;
import best_quizbot.infrastructure.persistence.repository.springdata.SpringDataQuestionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;


@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JpaAdminQuestionRepository.class, QuestionMapper.class})
class JpaAdminQuestionRepositoryTest {

    @Autowired
    private JpaAdminQuestionRepository repository;

    @Autowired
    private SpringDataQuestionRepository springDataRepo;

    private Question question;

    @BeforeEach
    void setUp() {
        springDataRepo.deleteAll();
        question = new Question(1, "fake or real", List.of("real", "fake"), Set.of(0, 1));
    }

    @DisplayName("createQuestion сохраняет вопрос с собственным id из БД, а не с id из Question")
    @Test
    void createQuestion_generatesOwnId() {
        repository.createQuestion(question);
        List<AdminQuestionView> all = repository.getAllQuestions();
        assertEquals(1, all.size());
        Question saved = all.get(0).question();
        assertEquals(question.text(), saved.text());
        assertEquals(question.answers(), saved.answers());
        assertEquals(question.correctAnswerIndexes(), saved.correctAnswerIndexes());
    }

    @DisplayName("createQuestion не позволяет создать вопрос, если передан null")
    @Test
    void createQuestion_doesNotAllowNullQuestion() {
        IllegalArgumentException exp = assertThrows(IllegalArgumentException.class,
                () -> repository.createQuestion(null));
        assertEquals("Question cannot be null", exp.getMessage());
    }

    @DisplayName("updateQuestion по id обновляет текст и набор ответов")
    @Test
    void updateQuestion_updatesTextAndAnswers() {
        repository.createQuestion(question);
        int id = repository.getAllQuestions().get(0).question().id();
        Question updated = new Question(id, "updated text", List.of("a", "b", "c"), Set.of(2));
        repository.updateQuestion(updated);
        AdminQuestionView reloaded = repository.getQuestion(id);
        assertEquals("updated text", reloaded.question().text());
        assertEquals(List.of("a", "b", "c"), reloaded.question().answers());
        assertEquals(Set.of(2), reloaded.question().correctAnswerIndexes());
    }

    @DisplayName("updateQuestion не позволяет обновить вопрос, если передан null")
    @Test
    void updateQuestion_doesNotAllowNullQuestion() {
        IllegalArgumentException exp = assertThrows(IllegalArgumentException.class,
                () -> repository.updateQuestion(null));
        assertEquals("Question cannot be null", exp.getMessage());
    }

    @DisplayName("updateQuestion бросает исключение для несуществующего id")
    @Test
    void updateQuestion_throwsForMissingId() {
        Question missing = new Question(999999, "text", List.of("a", "b"), Set.of(0));
        IllegalArgumentException exp = assertThrows(IllegalArgumentException.class,
                () -> repository.updateQuestion(missing));
        assertEquals("Question not found with id: 999999", exp.getMessage());
    }


    @DisplayName("updateQuestion уменьшает число ответов, переиспользуя старые position")
    @Test
    void updateQuestion_shrinksAnswerCountReusingPositions() {
        repository.createQuestion(question);
        int id = repository.getAllQuestions().get(0).question().id();

        Question updated = new Question(id, "updated", List.of("only"), Set.of(0));
        repository.updateQuestion(updated);

        AdminQuestionView reloaded = repository.getQuestion(id);
        assertEquals(List.of("only"), reloaded.question().answers());
        assertEquals(Set.of(0), reloaded.question().correctAnswerIndexes());
    }

    @DisplayName("updateQuestion можно вызвать несколько раз подряд, не накапливая старые ответы")
    @Test
    void updateQuestion_multipleUpdatesDoNotAccumulateOldAnswers() {
        repository.createQuestion(question);
        int id = repository.getAllQuestions().get(0).question().id();

        repository.updateQuestion(new Question(id, "v2", List.of("a", "b"), Set.of(0)));
        repository.updateQuestion(new Question(id, "v3", List.of("c", "d", "e"), Set.of(1)));

        AdminQuestionView reloaded = repository.getQuestion(id);
        assertEquals("v3", reloaded.question().text());
        assertEquals(List.of("c", "d", "e"), reloaded.question().answers());
        assertEquals(Set.of(1), reloaded.question().correctAnswerIndexes());
    }

    @DisplayName("deleteQuestion архивирует существующий вопрос")
    @Test
    void deleteQuestion_archivesExistingQuestion() {
        repository.createQuestion(question);
        long id = repository.getAllQuestions().getFirst().question().id();
        repository.archiveQuestion(id);

        assertNotNull(springDataRepo.findById(id).orElseThrow().getArchivedAt());
    }

    @DisplayName("deleteQuestion бросает исключение для несуществующего id")
    @Test
    void deleteQuestion_throwsForMissingId() {
        IllegalArgumentException exp = assertThrows(IllegalArgumentException.class,
                () -> repository.archiveQuestion(999999L));
        assertEquals("Question not found with id: 999999", exp.getMessage());
    }

    @DisplayName("getQuestion возвращает вопрос по сгенерированному id")
    @Test
    void getQuestion_returnsCreatedQuestion() {
        repository.createQuestion(question);
        int id = repository.getAllQuestions().get(0).question().id();
        AdminQuestionView found = repository.getQuestion(id);
        assertEquals(id, found.question().id());
        assertEquals(question.text(), found.question().text());
        assertEquals(question.answers(), found.question().answers());
        assertEquals(question.correctAnswerIndexes(), found.question().correctAnswerIndexes());
    }

    @DisplayName("getQuestion бросает исключение для несуществующего id")
    @Test
    void getQuestion_throwsForMissingId() {
        IllegalArgumentException exp = assertThrows(IllegalArgumentException.class,
                () -> repository.getQuestion(999999L));
        assertEquals("Question not found with id: 999999", exp.getMessage());
    }

    @DisplayName("getAllQuestions возвращает пустой список, если вопросов нет")
    @Test
    void getAllQuestions_returnsEmptyListWhenNoQuestions() {
        assertTrue(repository.getAllQuestions().isEmpty());
    }

    @DisplayName("getAllQuestions возвращает все созданные вопросы")
    @Test
    void getAllQuestions_returnsAllCreatedQuestions() {
        repository.createQuestion(question);
        repository.createQuestion(new Question(1, "second question", List.of("x", "y"), Set.of(1)));
        List<AdminQuestionView> all = repository.getAllQuestions();
        assertEquals(2, all.size());
    }

    @DisplayName("getQuestion возвращает архивный вопрос с временем архивации")
    @Test
    void getQuestion_returnsArchivedQuestionWithArchivedAt() {
        repository.createQuestion(question);
        long id = repository.getAllQuestions().getFirst().question().id();

        repository.archiveQuestion(id);

        AdminQuestionView found = repository.getQuestion(id);

        /// Архивные от админа не скрываются - иначе их нельзя было бы восстановить
        assertNotNull(found);
        assertEquals(id, found.question().id());
        assertNotNull(found.archivedAt());
    }

    @DisplayName("getQuestion возвращает существующий неархивный вопрос")
    @Test
    void getQuestion_returnsActiveQuestion() {
        repository.createQuestion(question);
        long id = repository.getAllQuestions().getFirst().question().id();

        AdminQuestionView found = repository.getQuestion(id);

        assertNotNull(found);
        assertEquals(id, found.question().id());
        assertEquals(question.text(), found.question().text());
        assertEquals(question.answers(), found.question().answers());
        assertEquals(question.correctAnswerIndexes(), found.question().correctAnswerIndexes());
    }

    @DisplayName("getAllQuestions возвращает и архивные, и активные вопросы")
    @Test
    void getAllQuestions_includesArchivedQuestions() {
        repository.createQuestion(question);

        Question secondQuestion = new Question(
                2,
                "second question",
                List.of("a", "b"),
                Set.of(0)
        );

        repository.createQuestion(secondQuestion);

        List<AdminQuestionView> beforeArchiving = repository.getAllQuestions();
        assertEquals(2, beforeArchiving.size());

        long archivedId = beforeArchiving.getFirst().question().id();

        repository.archiveQuestion(archivedId);

        List<AdminQuestionView> afterArchiving = repository.getAllQuestions();

        /// Список не сокращается: меняется только статус архивации у одного вопроса
        assertEquals(2, afterArchiving.size());
        assertEquals(1, afterArchiving.stream().filter(v -> v.archivedAt() != null).count());
        assertEquals(1, afterArchiving.stream().filter(v -> v.archivedAt() == null).count());
    }

    @DisplayName("Архивный вопрос остаётся в БД, а не удаляется физически")
    @Test
    void getAllQuestions_archivedQuestionsRemainInDatabase() {
        repository.createQuestion(question);
        assertNotNull(repository.getAllQuestions().getFirst());
        long id = repository.getAllQuestions().getFirst().question().id();

        repository.archiveQuestion(id);

        /// Строка на месте - поэтому ссылки из quiz_session_questions не рвутся
        assertTrue(springDataRepo.findById(id).isPresent());
        assertNotNull(springDataRepo.findById(id).orElseThrow().getArchivedAt());
        assertEquals(1, repository.getAllQuestions().size());
    }

    @DisplayName("restoreQuestion снимает архивацию")
    @Test
    void restoreQuestion_clearsArchivedAt() {
        repository.createQuestion(question);
        long id = repository.getAllQuestions().getFirst().question().id();

        repository.archiveQuestion(id);
        assertNotNull(repository.getQuestion(id).archivedAt());

        repository.restoreQuestion(id);

        assertNull(repository.getQuestion(id).archivedAt());
    }

    @DisplayName("restoreQuestion для неизвестного id бросает IllegalArgumentException")
    @Test
    void restoreQuestion_unknownId_throws() {
        IllegalArgumentException thrown = assertThrows(
                IllegalArgumentException.class,
                () -> repository.restoreQuestion(999L)
        );

        assertEquals("Question not found with id: 999", thrown.getMessage());
    }
}