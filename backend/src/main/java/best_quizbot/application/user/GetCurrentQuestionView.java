package best_quizbot.application.user;

import best_quizbot.application.port.QuizRepository;
import best_quizbot.application.user.dto.QuestionView;
import best_quizbot.application.user.dto.QuizSession;
import best_quizbot.domain.Question;
import best_quizbot.domain.Quiz;

/**
 * 
 * GetCurrentQuestionView - класс, в котором осуществляется предоставление юзеру обзора текущего 
 *                          вопроса в квизе текущей квиз-сессии юзера
 */
public class GetCurrentQuestionView {

    /* Интерфейс репозитория, в котором хранятся данные о квизах*/
    private final QuizRepository quizRepository;

    /* Конструктор, создает объект GetCurrentQuestionView с конкретным интерфейсом репозитория квизов*/
    public GetCurrentQuestionView (QuizRepository quizRepository) 
    {
        this.quizRepository = quizRepository;
    }

    /**
     * execute - метод, возвращающий обзор текущего вопроса квиза из текущей сессии юзера
     * @param telegramId - tg ID юзера
     * @return обзор текущего вопроса в квизе активной сессии
     * @throws IllegalArgumentException если telegramId <= 0
     * @throws IllegalStateException если не нашлось активной сессии для этого telegramId
     */
    public QuestionView execute(long telegramId)
    {
        if (telegramId <= 0)
            throw new IllegalArgumentException("Telegram id must be positive");

        /* Ищем текущую сессию */
        QuizSession session = quizRepository.findQuizSessionByTelegramId(telegramId)
            .orElseThrow( () -> new IllegalStateException("No active quiz for user with tg id: " + telegramId) );

        /* Берем квиз из текущей сессии */
        Quiz quiz = session.quiz();

        /* Берем текущий вопрос из квиза */
        Question currentQuestion = quiz.getQuestions().get(quiz.getCurrentQuestionIndex());

        /* Возвращаем обзор на текущий вопрос */
        return QuestionView.from(currentQuestion);
    }
}
