package best_quizbot.infrastructure.persistence.entity;

import best_quizbot.infrastructure.persistence.converter.LocalDateTimeStringConverter;
import jakarta.persistence.*;

import java.time.LocalDateTime;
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

    @OneToMany(
            mappedBy = "question",
            cascade = CascadeType.REMOVE,
            orphanRemoval = true
    )
    private List<QuizSessionQuestionEntity> sessionLinks = new ArrayList<>();

    /// archived_at text - null у активного вопроса, время архивации у архивного
    @Column(name = "archived_at")
    @Convert(converter = LocalDateTimeStringConverter.class)
    private LocalDateTime archivedAt;


    /// Required by JPA
    protected QuestionEntity() {}

    /**
     * Помечает вопрос архивным: он перестаёт попадать в выдачу квиза,
     * но строка остаётся в БД, поэтому ссылки из quiz_session_questions не рвутся.
     * Повторный вызов ничего не меняет.
     */
    public void archive(LocalDateTime now) {
        if (now == null)
            throw new IllegalArgumentException("Archive time must not be null");
        if (archivedAt == null)
            this.archivedAt = now;
    }

    public boolean isArchived() {
        return archivedAt != null;
    }

    public LocalDateTime getArchivedAt() {
        return archivedAt;
    }

    /**
     * Снимает признак архивации: вопрос снова попадает в выдачу квиза.
     * Для неархивного вопроса вызов ничего не меняет.
     */
    public void restore(){
        this.archivedAt = null;
    }

    /**
     * Конструктор для создания нового объекта `QuestionEntity` с указанным текстом.
     *
     * @param text Текст вопроса
     * @throws IllegalArgumentException если текст вопроса пустой или равен null
     */
    public QuestionEntity(String text) {
        if (text == null || text.isBlank())
            throw new IllegalArgumentException("Question text must not be blank");
        this.text = text;
    }

    /**
     * Добавляет новый ответ в список answers
     * @param position - позиция ответа в answers
     * @param text - текст ответа
     * @param isCorrect - задает правильность ответа
     * @return созданный объект ответа
     * @throws IllegalArgumentException если position равна null или некорректна;
     *                                  если text равен null или пустой
     * @throws NullPointerException если question равен null
     */
    public QuestionAnswersEntity addAnswer(Integer position, String text, boolean isCorrect) {
        QuestionAnswersEntity answer = new QuestionAnswersEntity(this, position, text, isCorrect);
        answers.add(answer);
        return answer;
    }

    /**
     * Добавляет новый неверный ответ в список answers (через другой конструктор)
     * @param position - позиция ответа в answers
     * @param text - текст ответа
     * @return созданный объект ответа
     */
    public QuestionAnswersEntity addFalseAnswer(Integer position, String text) {
        QuestionAnswersEntity answer = new QuestionAnswersEntity(this, position, text);
        answers.add(answer);
        return answer;
    }

    public void clearAnswers() {
        answers.clear();
    }

    /** Удаляет ответ из списка answers по его позиции,
     * а затем перенумеровывает все ответы, которые находились после удалённого.
     *
     * @param position - позиция в списке ответа, который нужно удалить
     * @throws IllegalArgumentException если не удалось удалить (найти) нужный ответ;
     *                                  при выходе новой нумерации за пределы массива
     */
    public void removeAnswerAt(int position) {
        boolean removed = answers.removeIf(a -> a.getPosition().equals(position));
        if (!removed) throw new IllegalArgumentException("No answer at position " + position);

        for (QuestionAnswersEntity answer : answers) {
            if (answer.getPosition() > position) {
                answer.setPosition(answer.getPosition() - 1);
            }
        }
    }

    /** Устанавливает текст вопроса
     *
     * @param text - текст вопроса на установку
     * @throws IllegalArgumentException текст вопроса пустой или равен null
     */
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
