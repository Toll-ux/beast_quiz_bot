package best_quizbot.application.port;

import best_quizbot.domain.Question;

import java.util.List;

public interface AdminQuestionRepository {
    /**CRUD operations for questions.
     * Наличие правильного ответа уже гарантировано доменным классом Question
     * (его конструктор не даёт создать вопрос с пустым correctAnswerIndexes) —
     * отдельной проверки на этом уровне не требуется.
     */

    /** @throws IllegalArgumentException если question == null */
    void createQuestion(Question question) throws IllegalArgumentException;

    /** @throws IllegalArgumentException если question == null, либо вопрос с таким id не найден */
    void updateQuestion(Question question) throws IllegalArgumentException;

    /** @throws IllegalArgumentException если вопрос с таким id не найден */
    void archiveQuestion(long questionId) throws IllegalArgumentException;

    /**
     * @throws IllegalArgumentException если вопрос с таким id не найден
     */
    void restoreQuestion(long questionId) throws IllegalArgumentException;

    /** @throws IllegalArgumentException если вопрос с таким id не найден */
    AdminQuestionView getQuestion(long questionId) throws IllegalArgumentException;

    /** @return список всех вопросов, без фильтрации*/
    List<AdminQuestionView> getAllQuestions();
}
