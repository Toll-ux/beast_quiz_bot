package best_quizbot.infrastructure.persistence.entity;

import best_quizbot.infrastructure.persistence.converter.LocalDateTimeStringConverter;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "answer_results",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "answer_results_session_question_option_unique",
                        columnNames = {
                                "session_id",
                                "question_id",
                                "selected_option_id"
                        }
                )
        }
)
public class AnswerResultEntity {

    // id INTEGER PRIMARY KEY AUTOINCREMENT
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, columnDefinition = "integer")
    private Long id;

    // question_id участвует в обоих FK ниже (на quiz_session_questions и на question_answers),
    // поэтому Hibernate не может сам записывать его через обе @ManyToOne-связи одновременно
    // (checkPropertyConsistency требует одинаковые insertable/updatable для всех колонок одной связи).
    // Пишем session_id/question_id/selected_option_id через обычные @Column, а обе связи делаем
    // полностью read-only (insertable = false, updatable = false на всех их колонках).
    @Column(name = "session_id", nullable = false, updatable = false, columnDefinition = "integer")
    private Long sessionId;

    @Column(name = "question_id", nullable = false, updatable = false, columnDefinition = "integer")
    private Integer questionId;

    @Column(name = "selected_option_id", nullable = false, updatable = false)
    private Integer selectedOptionId;

    // FOREIGN KEY (session_id, question_id)
    // REFERENCES quiz_session_questions (session_id, question_id)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns({
            @JoinColumn(
                    name = "session_id",
                    referencedColumnName = "session_id",
                    nullable = false,
                    insertable = false,
                    updatable = false
            ),
            @JoinColumn(
                    name = "question_id",
                    referencedColumnName = "question_id",
                    nullable = false,
                    insertable = false,
                    updatable = false
            )
    })
    private QuizSessionQuestionEntity session_question;

    // FOREIGN KEY (question_id, selected_option_id)
    // REFERENCES question_answers (question_id, id)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns({
            @JoinColumn(
                    name = "question_id",
                    referencedColumnName = "question_id",
                    nullable = false,
                    insertable = false,
                    updatable = false
            ),
            @JoinColumn(
                    name = "selected_option_id",
                    referencedColumnName = "id",
                    nullable = false,
                    insertable = false,
                    updatable = false
            )
    })
    private QuestionAnswersEntity selected_option;

    @Convert(converter = LocalDateTimeStringConverter.class)
    @Column(name = "answered_at", nullable = false)
    private LocalDateTime answered_at;

    // Required by JPA
    protected AnswerResultEntity() {}

    /** Конструктор для создания нового объекта `AnswerResultEntity`
     *
     * @param sessionQuestion - вопрос сессии, к которому относится ответ
     * @param selectedOption - выбранные пользователем ответы (в виде объекта)
     * @param answered_at - время отправки ответа
     * @throws IllegalArgumentException если sessionQuestion == null;
     *                                  если selectedOption == null;
     *                                  если answered_at == null
     */
    public AnswerResultEntity(
            QuizSessionQuestionEntity sessionQuestion,
            QuestionAnswersEntity selectedOption,
            LocalDateTime answered_at
    ) {
        if (sessionQuestion == null)
            throw new IllegalArgumentException("Session question must not be null");

        if (selectedOption == null)
            throw new IllegalArgumentException("Selected option must not be null");

        if (answered_at == null)
            throw new IllegalArgumentException("Answered datetime must not be null");

        this.session_question = sessionQuestion;
        this.selected_option = selectedOption;
        this.answered_at = answered_at;
        this.sessionId = sessionQuestion.getId().getSessionId();
        this.questionId = sessionQuestion.getId().getQuestionId();
        this.selectedOptionId = selectedOption.getId();
    }

    // Getters

    public Long getId() {
        return id;
    }

    public QuizSessionQuestionEntity getSession_question() {
        return session_question;
    }

    public QuestionAnswersEntity getSelected_option() {
        return selected_option;
    }

    public LocalDateTime getAnswered_at() {
        return answered_at;
    }

    // Setters

    /** Устанавливает время ответа на вопрос
     *
     * @param answered_at - время на установку
     * @throws IllegalArgumentException если answered_at == null
     */
    public void setAnswered_at(LocalDateTime answered_at) {
        if (answered_at == null)
            throw new IllegalArgumentException("Answered datetime must not be null");

        this.answered_at = answered_at;
    }
}