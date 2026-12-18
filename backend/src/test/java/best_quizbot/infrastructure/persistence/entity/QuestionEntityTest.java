package best_quizbot.infrastructure.persistence.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class QuestionEntityTest {

    @Autowired
    private TestEntityManager entityManager;

    private QuestionEntity question;
    private QuestionEntity secondQuestion;

    @BeforeEach
    void setUp() {
        question = new QuestionEntity(
                "Из перечисленных имен выберите имена участников проекта."
        );

        question.addAnswer(0, "Дима", true);
        question.addAnswer(1, "Андрей", false);
        question.addAnswer(2, "Саша", true);
        question.addAnswer(3, "Кира", true);

        secondQuestion = new QuestionEntity(
                "Выберите ?Rjulf?"
        );

        entityManager.persist(question);
        entityManager.persist(secondQuestion);
        entityManager.flush();
    }

    @DisplayName("Конструктор отклоняет null вместо текста вопроса")
    @Test
    void constructorWithNullText() {
        assertThrows(IllegalArgumentException.class, () -> new QuestionEntity(null));
    }

    @DisplayName("Конструктор отклоняет пустой и состоящий из пробелов текст вопроса")
    @Test
    void constructorWithBlankText() {
        assertThrows(IllegalArgumentException.class, () -> new QuestionEntity(""));
        assertThrows(IllegalArgumentException.class, () -> new QuestionEntity("   "));
        assertThrows(IllegalArgumentException.class, () -> new QuestionEntity("\t\n"));
        assertThrows(IllegalArgumentException.class, () -> new QuestionEntity("\t"));
        assertThrows(IllegalArgumentException.class, () -> new QuestionEntity("\n"));
    }


    @DisplayName("Добавление ответов сохраняет их текст и признак правильности")
    @Test
    void addAnswer() {
        assertNotNull(secondQuestion.getAnswers());
        assertEquals(0, secondQuestion.getAnswers().size());

        secondQuestion.addAnswer(0, "Answer 1", true);
        assertEquals(1, secondQuestion.getAnswers().size());
        assertEquals("Answer 1", secondQuestion.getAnswers().get(0).getText());
        assertTrue(secondQuestion.getAnswers().get(0).isCorrect());

        secondQuestion.addAnswer(1, "Answer 2", false);
        assertEquals(2, secondQuestion.getAnswers().size());
        assertEquals("Answer 2", secondQuestion.getAnswers().get(1).getText());
        assertFalse(secondQuestion.getAnswers().get(1).isCorrect());

        secondQuestion.addFalseAnswer(2, "Answer 3");
        assertEquals(3, secondQuestion.getAnswers().size());
        assertEquals("Answer 3", secondQuestion.getAnswers().get(2).getText());
        assertFalse(secondQuestion.getAnswers().get(2).isCorrect());

    }

    @DisplayName("Добавление ответа отклоняет null вместо позиции")
    @Test
    void addAnswerWithNullPosition() {
        assertThrows(IllegalArgumentException.class, () -> question.addAnswer(null, "Some text", true));
    }

    @DisplayName("Удаление ответа сдвигает позиции оставшихся ответов")
    @Test
    void removeAnswerAt() {
        assertEquals(4, question.getAnswers().size());
        question.removeAnswerAt(1);
        assertEquals(3, question.getAnswers().size());

        assertEquals("Дима", question.getAnswers().get(0).getText());
        assertEquals("Саша", question.getAnswers().get(1).getText());
        assertEquals("Кира", question.getAnswers().get(2).getText());

        assertEquals(Integer.valueOf(0), question.getAnswers().get(0).getPosition());
        assertEquals(Integer.valueOf(1), question.getAnswers().get(1).getPosition());
        assertEquals(Integer.valueOf(2), question.getAnswers().get(2).getPosition());
    }

    @DisplayName("Удаление ответа отклоняет отсутствующую позицию")
    @Test
    void removeAnswerAtWithNonExistingPosition() {
        assertThrows(IllegalArgumentException.class, () -> question.removeAnswerAt(10));
        assertDoesNotThrow(() -> question.removeAnswerAt(1));
    }

    @DisplayName("Изменение текста вопроса сохраняет корректное значение и отклоняет null")
    @Test
    void setText() {
        assertThrows(IllegalArgumentException.class, () -> question.setText(null));
        String newText = "New question text";
        question.setText(newText);
        assertEquals(newText, question.getText());
    }

    @DisplayName("Изменение текста вопроса отклоняет пустое и состоящее из пробелов значение")
    @Test
    void setTextWithBlankValue() {
        assertThrows(IllegalArgumentException.class, () -> question.setText(""));
        assertThrows(IllegalArgumentException.class, () -> question.setText("   "));
        assertThrows(IllegalArgumentException.class, () -> question.setText("\t\n"));
        assertThrows(IllegalArgumentException.class, () -> question.setText("\t"));
        assertThrows(IllegalArgumentException.class, () -> question.setText("\n"));
    }

    @DisplayName("Изменение текста вопроса отклоняет null")
    @Test
    void setTextWithNullValue() {
        assertThrows(IllegalArgumentException.class, () -> question.setText(null));
    }

    @DisplayName("Геттер возвращает текст вопроса")
    @Test
    void getText() {
        assertNotNull(question.getText());
        assertEquals("Из перечисленных имен выберите имена участников проекта.", question.getText());
        assertNotNull(secondQuestion.getText());
        assertEquals("Выберите ?Rjulf?", secondQuestion.getText());
    }

    @DisplayName("Сохраненным вопросам присваиваются уникальные идентификаторы")
    @Test
    void getId() {
        assertNotNull(question.getId());
        assertNotEquals(0, question.getId());
        assertNotNull(secondQuestion.getId());
        assertNotEquals(0, secondQuestion.getId());
        assertNotEquals(question.getId(), secondQuestion.getId());
        assertTrue(question.getId() > 0);
        assertTrue(secondQuestion.getId() > 0);
        assertEquals(question.getId() + 1, secondQuestion.getId());
    }


    @DisplayName("Геттер возвращает ответы вопроса в заданном порядке")
    @Test
    void getAnswers() {
        assertNotNull(question.getAnswers());
        assertEquals(4, question.getAnswers().size());
        assertEquals("Дима", question.getAnswers().get(0).getText());
        assertEquals("Андрей", question.getAnswers().get(1).getText());
        assertEquals("Саша", question.getAnswers().get(2).getText());
        assertEquals("Кира", question.getAnswers().get(3).getText());
        assertNotNull(secondQuestion.getAnswers());
        assertEquals(0, secondQuestion.getAnswers().size());
    }

    @DisplayName("Очищает список ответов")
    @Test
    void clearAnswers(){
        question.clearAnswers();
        assertEquals(0, question.getAnswers().size());
    }

    @DisplayName("Сохраняет и загружает вопрос")
    @Test
    void shouldPersistAndLoadQuestionEntity(){
        entityManager.persist(question);
        entityManager.flush();
        QuestionEntity qe = entityManager.find(QuestionEntity.class, question.getId());
        assertNotNull(qe);
        assertEquals(question.getId(), qe.getId());
        assertEquals(question.getText(), qe.getText());
        assertEquals(question.getAnswers().size(), qe.getAnswers().size());
        for (QuestionAnswersEntity answer : question.getAnswers()){
            assertTrue(qe.getAnswers().contains(answer));
        }
    }

    //Archive

    @DisplayName("Архивирует вопрос и сохраняет время архивации")
    @Test
    void archive() {
        LocalDateTime archiveTime = LocalDateTime.of(2026, 12, 15, 12, 30);

        assertFalse(question.isArchived());
        assertNull(question.getArchivedAt());

        question.archive(archiveTime);

        assertTrue(question.isArchived());
        assertEquals(archiveTime, question.getArchivedAt());
    }

    @DisplayName("Архивация отклоняет null вместо времени")
    @Test
    void archiveWithNullTime() {
        assertThrows(
                IllegalArgumentException.class,
                () -> question.archive(null)
        );

        assertFalse(question.isArchived());
        assertNull(question.getArchivedAt());
    }

    @DisplayName("Повторная архивация не изменяет первоначальное время архивации")
    @Test
    void archiveTwice() {
        LocalDateTime firstArchiveTime = LocalDateTime.of(2026, 12, 15, 12, 30);
        LocalDateTime secondArchiveTime = LocalDateTime.of(2026, 12, 16, 15, 45);

        question.archive(firstArchiveTime);

        question.archive(secondArchiveTime);

        assertTrue(question.isArchived());
        assertEquals(firstArchiveTime, question.getArchivedAt());
    }

    @DisplayName("Активный вопрос не считается архивным")
    @Test
    void isArchivedReturnsFalseForActiveQuestion() {
        assertFalse(question.isArchived());
    }

    @DisplayName("Архивный вопрос считается архивным")
    @Test
    void isArchivedReturnsTrueForArchivedQuestion() {
        question.archive(LocalDateTime.of(2026, 12, 15, 12, 30));

        assertTrue(question.isArchived());
    }

    @DisplayName("Геттер возвращает null для активного вопроса")
    @Test
    void getArchivedAtReturnsNullForActiveQuestion() {
        assertNull(question.getArchivedAt());
    }

    @DisplayName("Геттер возвращает время архивации")
    @Test
    void getArchivedAtReturnsArchiveTime() {
        LocalDateTime archiveTime = LocalDateTime.of(2026, 12, 15, 12, 30);

        question.archive(archiveTime);

        assertEquals(archiveTime, question.getArchivedAt());
    }


    @DisplayName("Архив вызывается дважды сохраняет время первого архива")
    @Test
    void archive_calledTwice_keepsFirstArchiveTime(){
        LocalDateTime archiveTime1 = LocalDateTime.of(2026, 12, 15, 12, 30);
        LocalDateTime archiveTime2 = LocalDateTime.of(2027, 12, 13, 20, 30);
        question.archive(archiveTime1);
        question.archive(archiveTime2);

        assertEquals(archiveTime1, question.getArchivedAt());
    }

    @DisplayName("Восстановление активного вопроса ничего не делает")
    @Test
    void restore_onActiveQuestion_doesNothing(){
        assertNull(question.getArchivedAt());
        question.restore();
        assertNull(question.getArchivedAt());
    }

    @DisplayName("восстановить очищает дату архивации")
    @Test
    void restore_clearsArchivedAt(){
        LocalDateTime archiveTime = LocalDateTime.of(2026, 12, 15, 12, 30);
        question.archive(archiveTime);
        assertEquals(archiveTime, question.getArchivedAt());
        question.restore();
        assertNull(question.getArchivedAt());
    }
}