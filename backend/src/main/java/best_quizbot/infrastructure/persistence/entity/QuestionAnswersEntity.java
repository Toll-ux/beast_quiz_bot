package best_quizbot.infrastructure.persistence.entity;


import jakarta.persistence.*;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Objects;

@Entity
@Check(name = "question_answers_is_correct_boolean", constraints = "is_correct IN (0, 1)")
@Check(name = "question_answers_position_nonnegative", constraints = "position >= 0")
@Table(name = "question_answers",
        uniqueConstraints = {
        @UniqueConstraint(
                columnNames = {"question_id", "position"}
        ),
        @UniqueConstraint(
                columnNames = {"question_id", "id"}
        )
})
public class QuestionAnswersEntity {
    ///id INTEGER PRIMARY KEY AUTOINCREMENT
    @Id
    //бд генерирует id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private QuestionEntity question;

    @Column(name = "position", nullable = false)
    private Integer position;

    @Column(name = "text", nullable = false)
    private String text;

    @JdbcTypeCode(SqlTypes.INTEGER)
    @Column(name = "is_correct", nullable = false)
    private boolean isCorrect = false;




    /// Required by JPA
    protected QuestionAnswersEntity() {}

    /**
     * Constructor for creating a new QuestionAnswersEntity with the specified position, text, and isCorrect.
     *
     * @param position   The position of the answer.
     * @param text       The text of the answer.
     * @param isCorrect  Indicates whether the answer is correct.
     */
    public QuestionAnswersEntity(
            QuestionEntity question,
            Integer position,
            String text,
            boolean isCorrect
    ) {
        if (position == null || position < 0)
            throw new IllegalArgumentException("Position must be non-negative");
        if (text == null || text.isBlank())
            throw new IllegalArgumentException("Answer text must not be blank");

        this.question = Objects.requireNonNull(question, "question must not be null");
        this.position = position;
        this.text = text;
        this.isCorrect = isCorrect;
    }

    /** переопределяем конструктор без isCorrect, чтобы по умолчанию было false */
    public QuestionAnswersEntity(QuestionEntity question, Integer position, String text) {
        this(question, position, text, false);
    }

    public Integer getId() {
        return id;
    }

    public QuestionEntity getQuestion() {
        return question;
    }

    public Integer getPosition() {
        return position;
    }

    public String getText() {
        return text;
    }

    public boolean isCorrect() {
        return isCorrect;
    }

    public void setPosition(Integer position) {
        if (position == null || position < 0)
            throw new IllegalArgumentException("Position must be non-negative");
        this.position = position;
    }

    public void setText(String text) {
        if (text == null || text.isBlank())
            throw new IllegalArgumentException("Answer text must not be blank");
        this.text = text;
    }

    public void setCorrect(boolean correct) {
        this.isCorrect = correct;
    }
}
