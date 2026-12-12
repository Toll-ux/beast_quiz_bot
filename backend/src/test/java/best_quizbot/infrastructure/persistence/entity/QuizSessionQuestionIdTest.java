package best_quizbot.infrastructure.persistence.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;


class QuizSessionQuestionIdTest {

    private final long sessionId = 1L;
    private final int questionId = 2;

    @DisplayName("Конструктор сохраняет sessionId и questionId")
    @Test
    void constructorStoresFields() {
        QuizSessionQuestionId id = new QuizSessionQuestionId(sessionId, questionId);

        assertEquals(sessionId, id.getSessionId());
        assertEquals(questionId, id.getQuestionId());
    }

    @DisplayName("equals: объект равен самому себе")
    @Test
    void equalsSameInstance() {
        QuizSessionQuestionId id = new QuizSessionQuestionId(sessionId, questionId);

        assertEquals(id, id);
    }

    @DisplayName("equals: разные экземпляры с одинаковыми sessionId и questionId равны")
    @Test
    void equalsSameValues() {
        QuizSessionQuestionId first = new QuizSessionQuestionId(sessionId, questionId);
        QuizSessionQuestionId second = new QuizSessionQuestionId(sessionId, questionId);

        assertEquals(first, second);
        assertEquals(second, first);
    }

    @DisplayName("equals: разные sessionId — не равны")
    @Test
    void equalsDifferentSessionId() {
        QuizSessionQuestionId first = new QuizSessionQuestionId(sessionId, questionId);
        QuizSessionQuestionId second = new QuizSessionQuestionId(sessionId + 1, questionId);

        assertNotEquals(first, second);
    }

    @DisplayName("equals: разные questionId — не равны")
    @Test
    void equalsDifferentQuestionId() {
        QuizSessionQuestionId first = new QuizSessionQuestionId(sessionId, questionId);
        QuizSessionQuestionId second = new QuizSessionQuestionId(sessionId, questionId + 1);

        assertNotEquals(first, second);
    }

    @DisplayName("equals: не равен null")
    @Test
    void equalsNull() {
        QuizSessionQuestionId id = new QuizSessionQuestionId(sessionId, questionId);

        assertNotEquals(null, id);
    }

    @DisplayName("equals: не равен объекту другого класса")
    @Test
    void equalsDifferentType() {
        QuizSessionQuestionId id = new QuizSessionQuestionId(sessionId, questionId);

        assertNotEquals("not a QuizSessionQuestionId", id);
    }

    @DisplayName("hashCode: у равных объектов совпадает hashCode")
    @Test
    void hashCodeMatchesForEqualObjects() {
        QuizSessionQuestionId first = new QuizSessionQuestionId(sessionId, questionId);
        QuizSessionQuestionId second = new QuizSessionQuestionId(sessionId, questionId);

        assertEquals(first.hashCode(), second.hashCode());
    }

    @DisplayName("Два экземпляра с одинаковыми значениями считаются одним ключом в HashSet")
    @Test
    void worksAsHashSetKey() {
        Set<QuizSessionQuestionId> ids = new HashSet<>();
        ids.add(new QuizSessionQuestionId(sessionId, questionId));
        ids.add(new QuizSessionQuestionId(sessionId, questionId));

        assertEquals(1, ids.size());
    }
}
