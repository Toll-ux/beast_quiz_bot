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
    public QuestionEntity(String text) {
        if (text == null || text.isBlank())
            throw new IllegalArgumentException("Question text must not be blank");
        this.text = text;
    }

    public QuestionAnswersEntity addAnswer(Integer position, String text, boolean isCorrect) {
        QuestionAnswersEntity answer = new QuestionAnswersEntity(this, position, text, isCorrect);
        answers.add(answer);
        return answer;
    }

    public QuestionAnswersEntity addFalseAnswer(Integer position, String text) {
        QuestionAnswersEntity answer = new QuestionAnswersEntity(this, position, text);
        answers.add(answer);
        return answer;
    }

    public void clearAnswers() {
        answers.clear();
    }

    public void removeAnswerAt(int position) {
        boolean removed = answers.removeIf(a -> a.getPosition().equals(position));
        if (!removed) throw new IllegalArgumentException("No answer at position " + position);

        for (QuestionAnswersEntity answer : answers) {
            if (answer.getPosition() > position) {
                answer.setPosition(answer.getPosition() - 1);
            }
        }
    }


    public void setText(String text) {
        if (text == null || text.isBlank())
            throw new IllegalArgumentException("Question text must not be blank");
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

}
