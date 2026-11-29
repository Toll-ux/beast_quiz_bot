package best_quizbot.infrastructure.persistence.entity;


import jakarta.persistence.*;
import org.hibernate.annotations.Check;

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
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private QuestionEntity question;

    @Column(name = "position", nullable = false)
    private Integer position;

    @Column(name = "text", nullable = false)
    private String text;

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
        if (question == null)
            throw new IllegalArgumentException("Question must not be null");
        if (position == null || position < 0)
            throw new IllegalArgumentException("Position must be non-negative");
        if (text == null || text.isBlank())
            throw new IllegalArgumentException("Answer text must not be blank");

        this.question = question;
        this.position = position;
        this.text = text;
        this.isCorrect = isCorrect;
    }

    /** переопределяем конструктор без isCorrect, чтобы по умолчанию было false */
    public QuestionAnswersEntity(QuestionEntity question, Integer position, String text) {
        this(question, position, text, false);
    }

    public Long getId() {
        return id;
    }

    public QuestionEntity getQuestionId() {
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
        this.position = position;
    }

    public void setText(String text) {
        this.text = text;
    }

    public void setCorrect(Boolean correct) {
        isCorrect = correct;
    }
}
