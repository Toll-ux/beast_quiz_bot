package best_quizbot.infrastructure.persistence.entity;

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
    @Column(name = "id", nullable = false)
    private Long id;

    // FOREIGN KEY (session_id, question_id)
    // REFERENCES quiz_session_questions (session_id, question_id)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns({
            @JoinColumn(
                    name = "session_id",
                    referencedColumnName = "session_id",
                    nullable = false
            ),
            @JoinColumn(
                    name = "question_id",
                    referencedColumnName = "question_id",
                    nullable = false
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
                    nullable = false
            )
    })
    private QuestionAnswersEntity selected_option;

    @Column(name = "answered_at", nullable = false)
    private LocalDateTime answered_at;

    // Required by JPA
    protected AnswerResultEntity() {}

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

    public void setAnswered_at(LocalDateTime answered_at) {
        if (answered_at == null)
            throw new IllegalArgumentException("Answered datetime must not be null");

        this.answered_at = answered_at;
    }
}