package best_quizbot.infrastructure.persistence.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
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

/**
 * Unit tests for the QuestionAnswersEntity class.
 * These tests verify the behavior of the entity's getters and setters.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class QuestionAnswersEntityTest {

    @Autowired
    private TestEntityManager entityManager;

    QuestionEntity question;

    @BeforeEach
    void setUp() {
        question = new QuestionEntity(
                "Из перечисленных имен выберите имена участников проекта."
                );

        QuestionAnswersEntity answ1 = question.addAnswer(0, "Дима", true);
        QuestionAnswersEntity answ2 = question.addAnswer(1, "Андрей", false);
        QuestionAnswersEntity answ3 = question.addAnswer(2, "Саша", true);
        QuestionAnswersEntity answ4 = question.addAnswer(3, "Кира", true);

        entityManager.persist(question);
        entityManager.flush();
    }

    @DisplayName("Test that the IDs of the answers are unique and not null")
    @Test
    void getId() {
        Set<Long> ids = new HashSet<>();
        for (QuestionAnswersEntity answer : question.getAnswers()) {
            assertNotNull(answer.getId());
            assertNotEquals(0, answer.getId());
            assertTrue(ids.add(answer.getId()), "Duplicate ID found: " + answer.getId());
        }
        assertEquals(ids.size(), question.getAnswers().size());
    }

    @Test
    void getQuestion() {
        for (QuestionAnswersEntity answer : question.getAnswers()) {
            assertEquals(question, answer.getQuestion());
        }
    }

    @Test
    void getPosition() {
        assertEquals(Integer.valueOf(0), question.getAnswers().get(0).getPosition());
        assertEquals(Integer.valueOf(1), question.getAnswers().get(1).getPosition());
        assertEquals(Integer.valueOf(2), question.getAnswers().get(2).getPosition());
        assertEquals(Integer.valueOf(3), question.getAnswers().get(3).getPosition());
    }

    @Test
    void getText() {
        assertEquals("Дима", question.getAnswers().get(0).getText());
        assertEquals("Андрей", question.getAnswers().get(1).getText());
        assertEquals("Саша", question.getAnswers().get(2).getText());
        assertEquals("Кира", question.getAnswers().get(3).getText());
    }

    @Test
    void isCorrect() {
        assertTrue(question.getAnswers().get(0).isCorrect());
        assertFalse(question.getAnswers().get(1).isCorrect());
        assertTrue(question.getAnswers().get(2).isCorrect());
        assertTrue(question.getAnswers().get(3).isCorrect());
    }
}