package best_quizbot.domain;

import java.util.List;
import java.util.Set;

/**Domain - Квиз*/
public class Quiz {
    /**Массив вопросов для пользователя*/
    private final List<Question> questions;
    /** Индекс в массиве вопросов, на котором сейчас пользователь*/
    private int currentQuestionIndex;
    /** Счет, набранный за этот квиз */
    private int score;
    private QuizStatus status;


    /** Конструктор создает квиз
     *
     * @param questions список подготовленных вопросов
     *
     * @throws IllegalArgumentException если questions пустой
     * @throws NullPointerException если questions = null
     */
    public Quiz(List<Question> questions) {
        if (questions == null)
            throw new NullPointerException("Question list can not be null");
        if (questions.isEmpty())
            throw new IllegalArgumentException("Question list is empty");

        this.questions = List.copyOf(questions);
        this.status = QuizStatus.NOT_STARTED;
        this.currentQuestionIndex = 0;
        this.score = 0;
    }

    /**Передается копия списка вопросов, чтобы не изменить оригинал*/
    public List<Question> getQuestions() {
        return  List.copyOf(questions);
    }

    public int getCurrentQuestionIndex() {
        return currentQuestionIndex;
    }

    public int getScore() {
        return score;
    }

    /**Функция меняет статус квиза с NOT_STARTED на IN_PROGRESS
     * @throws IllegalStateException если квиз не в NOT_STARTED
     */
    public void start() {
        if (status != QuizStatus.NOT_STARTED) {
            throw new IllegalStateException("Quiz cannot be started");
        }

        this.status = QuizStatus.IN_PROGRESS;
    }

    /**Функция меняет статус квиза с IN_PROGRESS на FINISHED
     * @throws IllegalStateException если квиз не в IN_PROGRESS
     */
    public void finish() {
        if (status != QuizStatus.IN_PROGRESS) {
            throw new IllegalStateException("Quiz is not in progress");
        }

        status = QuizStatus.FINISHED;
    }


    /**Функция меняет статус квиза с IN_PROGRESS на ABORTED
     * @throws IllegalStateException если квиз не в IN_PROGRESS
     */
    public void abort(){
        if (status != QuizStatus.IN_PROGRESS)
            throw new IllegalStateException("Quiz is not in progress");

        status = QuizStatus.ABORTED;
    }

    /**Проверяет ответ пользователя на текущий вопрос.
     * Создает копию текущего вопроса и сверяет у него ответ.
     * При правильном ответе начисляет очки.
     *
     * @param selectedAnswers индексы выбранных вариантов ответа
     * @throws NullPointerException если selectedAnswers равен null
     * @throws IllegalArgumentException если selectedAnswers пуст;
     *                                  если selectedAnswers содержит индекс за пределами списка ответов
     * @throws IllegalStateException если статус квиза не IN_PROGRESS
     * @throws IndexOutOfBoundsException если индекс рассматриваемого вопроса
     *                                   выходит за пределы списка вопросов в квизе
     * @return AnswerResult - результат ответа, данные ответы и правильные ответы
     */
    public AnswerResult submitAnswer(Set<Integer> selectedAnswers) {
        if (selectedAnswers == null)
            throw new NullPointerException(
                    "Selected Answers can not be null"
            );

        if (selectedAnswers.isEmpty())
            throw new IllegalArgumentException(
                    "Selected answers must not be Empty"
            );

        if (status != QuizStatus.IN_PROGRESS)
            throw new IllegalStateException("Quiz is not in progress");

        if (currentQuestionIndex > questions.size())
            throw new IndexOutOfBoundsException(
                    String.format(
                            "Question Index is out of range: %d > %d",
                            currentQuestionIndex,
                            questions.size())
            );


        Question question = questions.get(currentQuestionIndex);

        boolean correct = question.isCorrectAnswer(
                Set.copyOf(selectedAnswers)
        );

        if (correct) {
            score += calcScore();
        }

        return new AnswerResult(
                correct,
                Set.copyOf(selectedAnswers),
                question.correctAnswerIndexes()
        );
    }

    /**Формула для подсчета очков*/
    private int calcScore(){
        return 10;
    }

    /**Функция инкрементирует индекс в массиве вопросов
     * @throws IllegalStateException если статус квиза не IN_PROGRESS
     *
     *@see submitAnswer
     * в AnswerQuestion WARNING решен, но надо иметь это ввиду
     * WARNING: инкрементирует, даже если массив закончился,
     * возможен выход за границы массива
     */
    public void nextQuestion() {
        if (status != QuizStatus.IN_PROGRESS) {
            throw new IllegalStateException("Quiz is not in progress");
        }

        currentQuestionIndex++;
    }

    /**Функции показывающие состояние квиза, нужны для отладки*/
    public boolean isStarted(){
        return status == QuizStatus.IN_PROGRESS;
    }

    public boolean isFinished(){
        return status == QuizStatus.FINISHED;
    }

    public boolean isAborted(){
        return status == QuizStatus.ABORTED;
    }

    public boolean isDoingNothing(){
        return status == QuizStatus.NOT_STARTED;
    }

    public static Quiz restore(
            List<Question> questions,
            int currentQuestionIndex,
            int score,
            QuizStatus status
    ) {
        if (questions == null)
            throw new NullPointerException("Questions cannot be null");

        if (questions.isEmpty())
            throw new IllegalArgumentException("Questions cannot be empty");

        if (currentQuestionIndex < 0 ||
                currentQuestionIndex > questions.size()) {
            throw new IllegalArgumentException("Invalid question index");
        }

        if (score < 0)
            throw new IllegalArgumentException("Score cannot be negative");

        if (status == null)
            throw new NullPointerException("Status cannot be null");

        Quiz quiz = new Quiz(questions);

        quiz.currentQuestionIndex = currentQuestionIndex;
        quiz.score = score;
        quiz.status = status;

        return quiz;
    }

    public QuizStatus getStatus() { return this.status; }

}
