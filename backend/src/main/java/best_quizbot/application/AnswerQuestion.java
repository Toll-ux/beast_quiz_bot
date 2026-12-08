package best_quizbot.application;

import best_quizbot.application.port.QuizRepository;
import best_quizbot.domain.AnswerResult;
import best_quizbot.domain.Question;
import best_quizbot.domain.Quiz;

import java.util.NoSuchElementException;
import java.util.Set;

/**
 * 
 * AnswerQuestion - класс, в котором осуществляется проверка ответа клиента на корректность
 */

public class AnswerQuestion
{   /* Интерфейс репозитория, в котором хранятся данные о квизах*/
    private final QuizRepository quizRepository;
    /* Конструктор, создает объект AnswerQuestion с конкретным интерфейсом репозитория квизов*/
    public AnswerQuestion(QuizRepository quizRepository)
    {
        this.quizRepository = quizRepository;
    }
    /**
     * execute - метод, который закрепляет и проверяет ответ клиента на текущий вопрос текущей квиз сессии юзера
     * @param telegramId
     * @param questionId
     * @param selectedAnswers
     * @return возвращает по текущему вопросу: 1) правильный ли ответ, 2) список правильных ответов;
     * по квизу: 3) текущее число очков, набранное за квиз, 4) завершен ли квиз.
     *
     * @throws IllegalArgumentException если telegramId или questionId некорректны;
     *                                  если selectedAnswers пуст;
     *                                  если selectedAnswers содержит индекс за пределами списка ответов;
     *                                  если не удалось найти сессию в БД;
     *                                  если не удалось обновить сессию в БД
     * @throws NullPointerException если selectedAnswers равен null;
     *                              если не удалось найти сессию в БД;
     *                              если не удалось обновить сессию в БД
     * @throws IllegalStateException если у юзера нет активного квиза;
     *                               если вопрос, на который ожидался ответ не совпадает
     *                               с переданным методу;
     *                               если статус квиза не IN_PROGRESS;
     *                               если не удалось обновить сессию в БД
     * @throws NoSuchElementException если не удалось обновить сессию в БД
     * @throws IndexOutOfBoundsException если индекс рассматриваемого вопроса выходит
     *                                   за пределы списка вопросов в квизе
     */
    public AnswerQuestionResult execute(long telegramId, int questionId, Set<Integer> selectedAnswers)
    {
        if (telegramId <= 0)
            throw new IllegalArgumentException("Telegram id must be positive");

        if (questionId <= 0)
            throw new IllegalArgumentException("Question id must be positive");

        if (selectedAnswers == null)
            throw new NullPointerException(
                    "Selected Answers can not be null"
            );
        if (selectedAnswers.isEmpty())
            throw new IllegalArgumentException(
                    "Selected answers must not be Empty"
            );
        /* Ищем текущую сессию */
        QuizSession session = quizRepository.findQuizSessionByTelegramId(telegramId)
            .orElseThrow( () -> new IllegalStateException("No active quiz for user with tg id: " + telegramId) );

        /* Берем квиз из текущей сессии */
        Quiz quiz = session.quiz();

        /* Берем текущий вопрос из квиза */
        Question currentQuestion = quiz.getQuestions().get(quiz.getCurrentQuestionIndex());

        /* Сравниваем переданный questionId с id текущего вопроса в квизе */
        if (currentQuestion.id() != questionId)
        {   /* Исключение, если id не совпадают */
            throw new IllegalStateException( "Answered the wrong question. Expected " + currentQuestion.id() 
            + ", got " + questionId );
        }

        /* Закрепляем ответ юзера (передаем ответ) */
        AnswerResult answerResult = quiz.submitAnswer(selectedAnswers);

        /* Создаем булеву переменную завершен ли квиз */
        boolean finished = false;

        /* Смотрим, был ли текущий вопрос последним */
        int nextIndex = quiz.getCurrentQuestionIndex() + 1;
        if ((nextIndex >= quiz.getQuestions().size()) || (nextIndex < quiz.getCurrentQuestionIndex())) //На случай оверфлоу - закрываем квиз
        {
            finished = true;
        } else {
            quiz.nextQuestion();
        }

        /* Обновляем состояние сессии юзера */
        quizRepository.updateQuizSession(session);

        return new AnswerQuestionResult(
            answerResult.correct(),
            answerResult.correctAnswers(),
            quiz.getScore(),
            finished
        );
    }
}