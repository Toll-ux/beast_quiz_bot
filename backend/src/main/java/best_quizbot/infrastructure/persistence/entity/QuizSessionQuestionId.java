package best_quizbot.infrastructure.persistence.entity;

import jakarta.persistence.*;

import java.io.Serializable;
import java.util.Objects;


/** Embeddable класс объединяет session_id и question_id для primary key таблицы quiz_session_questions
 */
@Embeddable
public class QuizSessionQuestionId implements Serializable {

    @Column(name = "session_id", nullable = false, columnDefinition = "integer")
    private Long sessionId;

    @Column(name = "question_id", nullable = false, columnDefinition = "integer")
    private Integer questionId;

    protected QuizSessionQuestionId() {}

    public QuizSessionQuestionId(Long sessionId, Integer questionId) {
        this.sessionId = sessionId;
        this.questionId = questionId;
    }

    public Long getSessionId() {
        return sessionId;
    }

    public Integer getQuestionId() {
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