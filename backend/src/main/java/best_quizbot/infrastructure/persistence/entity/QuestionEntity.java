package best_quizbot.infrastructure.persistence.entity;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "questions")
public class QuestionEntity {

    ///id INTEGER PRIMARY KEY
    @Id
    // бд сама генерирует id, поэтому используем стратегию IDENTITY
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Integer id;

    ///text text NOT NULL
    @Column(name = "text", nullable = false)
    private String text;

    @OneToMany(
            mappedBy = "question",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @OrderBy("position ASC")
    private List<QuestionAnswersEntity> answers = new ArrayList<>();

    /// Required by JPA
    protected QuestionEntity() {}

    /**
     * Constructor for creating a new QuestionEntity with the specified text.
     *
     * @param text The text of the question.
     */
    public QuestionEntity(String text, List<QuestionAnswersEntity> answers) {
        if (text == null || text.isBlank())
            throw new IllegalArgumentException("Question text must not be blank");
        if (answers == null)
            throw new IllegalArgumentException("Answers must not be null");

        this.text = text;
        this.answers = List.copyOf(answers);
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getText() {
        return text;
    }

    public Integer getId() {
        return id;
    }

    public List<QuestionAnswersEntity> getAnswers() {
        return List.copyOf(answers);
    }

    public void setAnswers(List<QuestionAnswersEntity> answers) {
        this.answers = List.copyOf(answers);
    }
}
