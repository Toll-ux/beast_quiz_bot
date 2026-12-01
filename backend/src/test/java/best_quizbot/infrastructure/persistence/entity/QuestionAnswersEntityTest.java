package best_quizbot.infrastructure.persistence.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.util.HashSet;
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

    private QuestionEntity question;

    @BeforeEach
    void setUp() {
        question = new QuestionEntity(
                "Из перечисленных имен выберите имена участников проекта."
                );

        question.addAnswer(0, "Дима", true);
        question.addAnswer(1, "Андрей", false);
        question.addAnswer(2, "Саша", true);
        question.addAnswer(3, "Кира", true);

        entityManager.persist(question);
        entityManager.flush();
    }

    @DisplayName("Test that the position cannot be set to null in constructor")
    @Test
    void constructorWithNullPosition() {
        assertThrows(IllegalArgumentException.class, () -> new QuestionAnswersEntity(question, null, "Some text", true));
        assertThrows(IllegalArgumentException.class, () -> new QuestionAnswersEntity(question, null, "Some text"));

    }

    @DisplayName("Test that the position cannot be set to negative value in constructor")
    @Test
    void constructorWithNegativePosition() {
        assertThrows(IllegalArgumentException.class, () -> new QuestionAnswersEntity(question, -1, "Some text", true));
        assertThrows(IllegalArgumentException.class, () -> new QuestionAnswersEntity(question, -1, "Some text"));
    }

    @DisplayName("Test that the text cannot be set to null in constructor")
    @Test
    void constructorWithNullText() {
        assertThrows(IllegalArgumentException.class, () -> new QuestionAnswersEntity(question, 1, null, true));
        assertThrows(IllegalArgumentException.class, () -> new QuestionAnswersEntity(question, 1, null));
    }

    @DisplayName("Test that the text cannot be set to empty string in constructor")
    @Test
    void constructorWithEmptyText() {
        assertThrows(IllegalArgumentException.class, () -> new QuestionAnswersEntity(question, 1, "", true));
        assertThrows(IllegalArgumentException.class, () -> new QuestionAnswersEntity(question, 1, ""));
    }

    @DisplayName("Test that the IDs of the answers are unique and not null")
    @Test
    void getId() {
        Set<Integer> ids = new HashSet<>();
        for (QuestionAnswersEntity answer : question.getAnswers()) {
            assertNotNull(answer.getId());
            assertNotEquals(0, answer.getId());
            assertTrue(ids.add(answer.getId()), "Duplicate ID found: " + answer.getId());
        }
        assertEquals(ids.size(), question.getAnswers().size());
    }

    @DisplayName("Test that the question associated with each answer is correct")
    @Test
    void getQuestion() {
        for (QuestionAnswersEntity answer : question.getAnswers()) {
            assertEquals(question, answer.getQuestion());
        }
    }

    @DisplayName("Test that the positions of the answers are correct")
    @Test
    void getPosition() {
        assertEquals(Integer.valueOf(0), question.getAnswers().get(0).getPosition());
        assertEquals(Integer.valueOf(1), question.getAnswers().get(1).getPosition());
        assertEquals(Integer.valueOf(2), question.getAnswers().get(2).getPosition());
        assertEquals(Integer.valueOf(3), question.getAnswers().get(3).getPosition());
    }

    @DisplayName("Test that the text of the answers is correct")
    @Test
    void getText() {
        assertEquals("Дима", question.getAnswers().get(0).getText());
        assertEquals("Андрей", question.getAnswers().get(1).getText());
        assertEquals("Саша", question.getAnswers().get(2).getText());
        assertEquals("Кира", question.getAnswers().get(3).getText());
    }

    @DisplayName("Test that the correctness of the answers is correct")
    @Test
    void isCorrect() {
        assertTrue(question.getAnswers().get(0).isCorrect());
        assertFalse(question.getAnswers().get(1).isCorrect());
        assertTrue(question.getAnswers().get(2).isCorrect());
        assertTrue(question.getAnswers().get(3).isCorrect());
    }

    @DisplayName("Test that the position of the answer can be set")
    @Test
    void setPosition() {
        QuestionAnswersEntity answer = question.getAnswers().get(0);
        answer.setPosition(10);
        assertEquals(Integer.valueOf(10), answer.getPosition());
    }

    @DisplayName("Test that the position of the answer cannot be set to null")
    @Test
    void setPositionToNull() {
        QuestionAnswersEntity answer = question.getAnswers().get(0);
        assertThrows(IllegalArgumentException.class, () -> answer.setPosition(null));
    }


    @DisplayName("Test that the position of the answer cannot be set to a negative value")
    @Test
    void setPositionToNotValidValue() {
        QuestionAnswersEntity answer = question.getAnswers().get(0);
        assertThrows(IllegalArgumentException.class, () -> answer.setPosition(-1));
    }

    @DisplayName("Test that the correctness of the answer can be set")
    @Test
    void setCorrect() {
        QuestionAnswersEntity answer = question.getAnswers().get(0);
        answer.setCorrect(false);
        assertFalse(answer.isCorrect());
    }


    @DisplayName("Test that the text of the answer cannot be set to null or blank")
    @Test
    void setTextToNullOrBlank() {
        QuestionAnswersEntity answer = question.getAnswers().get(0);
        assertThrows(IllegalArgumentException.class, () -> answer.setText(null));
        assertThrows(IllegalArgumentException.class, () -> answer.setText(""));
    }

    @DisplayName("Test that the text of the answer can be set to a valid value")
    @Test
    void setText() {
        QuestionAnswersEntity answer = question.getAnswers().get(0);
        answer.setText("New text");
        assertEquals("New text", answer.getText());
    }
}