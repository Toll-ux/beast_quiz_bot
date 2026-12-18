package best_quizbot.infrastructure.persistence.repository.springdata;

import best_quizbot.domain.Question;
import best_quizbot.infrastructure.persistence.entity.QuestionEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.junit.jupiter.api.Assertions.*;


@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class SpringDataQuestionRepositoryTest {

    @Autowired
    private SpringDataQuestionRepository repository;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
    }

    @DisplayName("Возвращает запрошенное количество случайных вопросов")
    @Test
    void shouldReturnRequestedNumberOfRandomQuestions() {
        repository.saveAll(List.of(
                new QuestionEntity("Question 1"),
                new QuestionEntity("Question 2"),
                new QuestionEntity("Question 3"),
                new QuestionEntity("Question 4"),
                new QuestionEntity("Question 5")
        ));
        repository.flush();

        List<QuestionEntity> result = repository.findQuestionsUnique(3);
        assertThat(result).hasSize(3);
    }

    @DisplayName("Не возвращает один и тот же вопрос несколько раз")
    @Test
    void shouldNotReturnDuplicateQuestions() {
        repository.saveAll(List.of(
                new QuestionEntity("Question 1"),
                new QuestionEntity("Question 2"),
                new QuestionEntity("Question 3"),
                new QuestionEntity("Question 4")
        ));
        repository.flush();

        List<QuestionEntity> result = repository.findQuestionsUnique(4);

        Set<Integer> ids = result.stream()
                .map(QuestionEntity::getId)
                .collect(Collectors.toSet());

        assertThat(ids).hasSize(result.size());
    }

    @DisplayName("Возвращает пустой список, если в базе нет вопросов")
    @Test
    void shouldReturnEmptyListWhenDatabaseIsEmpty() {
        List<QuestionEntity> result = repository.findQuestionsUnique(5);
        assertThat(result).isEmpty();
    }

    @DisplayName("Возвращает все доступные вопросы, если запрошено больше, чем есть в базе")
    @Test
    void shouldReturnAvailableQuestionsWhenRequestedCountIsGreater() {
        repository.saveAll(List.of(
                new QuestionEntity("Question 1"),
                new QuestionEntity("Question 2")
        ));
        repository.flush();

        List<QuestionEntity> result = repository.findQuestionsUnique(5);
        assertThat(result).hasSize(2);
    }


    @DisplayName("Поиск уникальных вопросов, исключая архивные вопросы")
    @Test
    void findQuestionsUnique_excludesArchivedQuestions(){
        QuestionEntity question1 = new QuestionEntity("Question 1");
        QuestionEntity question2 = new QuestionEntity("Question 2");
        question1.restore();
        question2.archive(LocalDateTime.now());

        repository.saveAll(List.of(
                question1,
                question2
        ));
        repository.flush();

        List<QuestionEntity> result = repository.findQuestionsUnique(5);
        assertThat(result).hasSize(1);
        assertThat(result).contains(question1);
    }


    @DisplayName("ArchivedAt = null учитывает только активные вопросы.")
    @Test
    void countByArchivedAtIsNull_countsOnlyActiveQuestions(){
        QuestionEntity question1 = new QuestionEntity("Question 1");
        QuestionEntity question2 = new QuestionEntity("Question 2");
        question1.restore();
        question2.archive(LocalDateTime.now());

        repository.saveAll(List.of(
                question1,
                question2
        ));
        repository.flush();

        assertThat(repository.countByArchivedAtIsNull()).isEqualTo(1);
    }


    @DisplayName("countByArchivedAtIsNull возвращает 0, если все вопросы архивные.")
    @Test
    void countByArchivedAtIsNull_returnsZeroWhenAllArchived(){
        QuestionEntity question1 = new QuestionEntity("Question 1");
        QuestionEntity question2 = new QuestionEntity("Question 2");
        question1.archive(LocalDateTime.now());
        question2.archive(LocalDateTime.now());

        repository.saveAll(List.of(
                question1,
                question2
        ));
        repository.flush();

        assertThat(repository.countByArchivedAtIsNull()).isEqualTo(0);
    }

}