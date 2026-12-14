package best_quizbot.infrastructure.persistence.entity;

import best_quizbot.domain.QuizStatus;
import best_quizbot.infrastructure.persistence.converter.LocalDateTimeStringConverter;
import jakarta.persistence.*;
import org.hibernate.annotations.Check;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Entity
@Check(name = "quiz_sessions_status_allowed", constraints = "status IN ('NOT_STARTED', 'IN_PROGRESS', 'FINISHED', 'ABORTED')")
@Check(name = "quiz_sessions_score_nonnegative", constraints = "score >= 0")
@Check(name = "quiz_sessions_current_question_nonnegative", constraints = "current_question_position >= 0")
@Table(name = "quiz_sessions")
public class QuizSessionEntity {
    // id INTEGER PRIMARY KEY
    @Id
    @Column(name = "id", nullable = false, columnDefinition = "integer")
    private Long id;

    // FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Column(name = "started_at", nullable=false)
    @Convert(converter = LocalDateTimeStringConverter.class)
    private LocalDateTime started_at;

    @Column(name = "finished_at")
    @Convert(converter = LocalDateTimeStringConverter.class)
    private LocalDateTime finished_at;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private QuizStatus status = QuizStatus.NOT_STARTED;

    @Column(name = "score", nullable=false)
    private Integer score = 0;

    @Column(name = "current_question_position", nullable=false)
    private Integer current_question_position = 0;

    @OneToMany(
            mappedBy = "session",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @OrderBy("position ASC")
    private List<QuizSessionQuestionEntity> questions = new ArrayList<>();



    // Required by JPA (no-argument constructor)
    protected QuizSessionEntity(){}

    /** Конструктор для создания нового объекта `QuizSessionEntity`.
     *
     * @param id - id сессии
     * @param user - пользователь, которому принадлежит сессия
     * @param started_at - время начала сессии
     * @throws IllegalArgumentException если id < 0;
     *                                  если user == null;
     *                                  если started_at == null
     */
    public QuizSessionEntity(
            Long id,
            UserEntity user,
            LocalDateTime started_at
    ) {
        if (id < 0)
            throw new IllegalArgumentException("id cannot be negative");
        if (user == null)
            throw new IllegalArgumentException("User must not be null");
        if (started_at == null)
            throw new IllegalArgumentException("Start datetime must not be null");

        this.id = id;
        this.user = user;
        this.started_at = started_at;
    }

    // Getters

    public Long getId() {
        return id;
    }

    public UserEntity getUser() {
        return user;
    }

    public LocalDateTime getStarted_at() {
        return started_at;
    }

    public Optional<LocalDateTime> getFinished_at() {
        return Optional.ofNullable(finished_at);
    }

    public Integer getScore() {
        return score;
    }

    public Integer getCurrent_question_position() {
        return current_question_position;
    }

    public List<QuizSessionQuestionEntity> getQuestions() {
        return questions;
    }

    public QuizStatus getStatus() { return status; }

    // Setters

    public void setStatus(QuizStatus status) { this.status = status; }

    public void setScore(Integer score) {
        this.score = score;
    }

    public void setCurrent_question_position(Integer current_question_position) {
        this.current_question_position = current_question_position;
    }

    public void setQuestions(List<QuizSessionQuestionEntity> questions) {
        this.questions = List.copyOf(questions);
    }

    public void setFinished_at(LocalDateTime finished_at) {
        this.finished_at = finished_at;
    }

}
