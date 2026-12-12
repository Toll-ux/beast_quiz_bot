package best_quizbot.infrastructure.persistence.entity;

import jakarta.persistence.*;

import java.io.Serializable;
import java.util.Objects;


/** Embeddable класс объединяет session_id и question_id для primary key таблицы quiz_session_questions
 */
@Embeddable
public class QuizSessionQuestionId implements Serializable {

    @Column(name = "session_id", nullable = false, columnDefinition = "integer")
    private long sessionId;

    @Column(name = "question_id", nullable = false, columnDefinition = "integer")
    private int questionId;

    protected QuizSessionQuestionId() {}

    public QuizSessionQuestionId(long sessionId, int questionId) {
        this.sessionId = sessionId;
        this.questionId = questionId;
    }

    public long getSessionId() {
        return sessionId;
    }

    public int getQuestionId() {
        return questionId;
    }

    // методы equals и hashcode обязательно переопределить для правильной работы таблицы

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof QuizSessionQuestionId that)) return false;
        return Objects.equals(sessionId, that.sessionId)
                && Objects.equals(questionId, that.questionId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(sessionId, questionId);
    }
}