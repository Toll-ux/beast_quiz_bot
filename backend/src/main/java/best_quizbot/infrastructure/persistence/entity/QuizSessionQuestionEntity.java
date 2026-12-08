package best_quizbot.infrastructure.persistence.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.Check;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "quiz_session_questions",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "quiz_session_questions_session_position_unique",
                        columnNames = {"session_id", "position"}
                )
        }
)
@Check(
        name = "quiz_session_questions_position_nonnegative",
        constraints = "position >= 0"
)
public class QuizSessionQuestionEntity {

    // PRIMARY KEY (session_id, question_id)
    @EmbeddedId
    private QuizSessionQuestionId id = new QuizSessionQuestionId();

    // FOREIGN KEY (session_id) REFERENCES quiz_sessions (id)
    @MapsId("sessionId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false, columnDefinition = "integer")
    private QuizSessionEntity session;

    // FOREIGN KEY (question_id) REFERENCES questions (id)
    @MapsId("questionId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false, columnDefinition = "integer")
    private QuestionEntity question;

    @Column(name = "position", nullable = false)
    private Integer position;

    @OneToMany(
            mappedBy = "session_question",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<AnswerResultEntity> answerResults = new ArrayList<>();

    // Required by JPA
    protected QuizSessionQuestionEntity() {}

    /**Конструктор для создания нового объекта `QuizSessionQuestionEntity`
     *
     * @param session - сессия, которой принадлежит вопрос
     * @param question - вопрос
     * @param position - позиция вопроса в сессии
     * @throws IllegalArgumentException если session равна null;
     *                                  если question равен null;
     *                                  если position равна null или некорректна
     */
    public QuizSessionQuestionEntity(
            QuizSessionEntity session,
            QuestionEntity question,
            Integer position
    ) {
        if (session == null)
            throw new IllegalArgumentException("Quiz session must not be null");

        if (question == null)
            throw new IllegalArgumentException("Question must not be null");

        if (position == null || position < 0)
            throw new IllegalArgumentException("Position must be nonnegative");

        this.session = session;
        this.question = question;
        this.position = position;
    }

    // Getters

    public List<AnswerResultEntity> getAnswerResults() {
        return List.copyOf(answerResults);
    }

    public QuizSessionQuestionId getId() {
        return id;
    }

    public QuizSessionEntity getSession() {
        return session;
    }

    public QuestionEntity getQuestion() {
        return question;
    }

    public Integer getPosition() {
        return position;
    }

    // Setters

    /** Устанавливает позицию вопроса в сессии
     *
     * @param position - позиция на установку
     * @throws IllegalArgumentException если position равна null или некорректна
     */
    public void setPosition(Integer position) {
        if (position == null || position < 0)
            throw new IllegalArgumentException("Position must be nonnegative");

        this.position = position;
    }

    /** Добавляет результат очередного ответа пользователя на вопрос в answerResults
     *
     * @param result - реузльтат ответа, который добавляет
     * @throws IllegalArgumentException если result равен null;
     *                                  если вопрос не принадлежит этой сессии
     */
    public void addAnswerResult(AnswerResultEntity result) {
        if (result == null)
            throw new IllegalArgumentException("Result must not be null");

        if (result.getSession_question() != this)
            throw new IllegalArgumentException(
                    "Answer result belongs to another session question"
            );

        answerResults.add(result);
    }

    public void removeAnswerResult(AnswerResultEntity result) {
        answerResults.remove(result);
    }
}