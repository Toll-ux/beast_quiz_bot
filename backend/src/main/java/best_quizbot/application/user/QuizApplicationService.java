package best_quizbot.application.user;

import best_quizbot.application.port.QuestionRepository;
import best_quizbot.application.port.QuizRepository;
import best_quizbot.application.port.UserRepository;
import best_quizbot.application.user.dto.AnswerQuestionResult;
import best_quizbot.application.user.dto.FinishQuizResult;
import best_quizbot.application.user.dto.LeaderboardEntry;
import best_quizbot.application.user.dto.QuestionView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.time.Clock;

/**
 * 
 * QuizApplicationService - один общий класс для всего сервиса best_quizbot.application
 */

@Service
public class QuizApplicationService
{

    // Объекты StartQuiz, AnswerQuestion, FinishQuiz, LeaderBoard созданные по определенному набору интерфейсов репозиториев
    private final StartQuiz startQuiz;
    private final GetCurrentQuestionView getCurrentQuestionView;
    private final AnswerQuestion answerQuestion;
    private final FinishQuiz finishQuiz;
    private final LeaderBoard leaderBoard;
    /// Чтение количества доступных вопросов не требует отдельного сценария, поэтому репозиторий используется напрямую
    private final QuestionRepository questionRepository;

    // Конструктор объекта QuizApplicationService на основе связки интерфейсов репозиториев вопросов, квизов, юзеров и лидерборда
    public QuizApplicationService(
        QuestionRepository questionRepository,
        QuizRepository quizRepository,
        UserRepository userRepository,
        Clock clock
    ) {
        this.questionRepository = questionRepository;
        this.startQuiz = new StartQuiz(userRepository, questionRepository, quizRepository, clock);
        this.getCurrentQuestionView = new GetCurrentQuestionView(quizRepository);
        this.answerQuestion = new AnswerQuestion(quizRepository);
        this.finishQuiz = new FinishQuiz(quizRepository, userRepository);
        this.leaderBoard = new LeaderBoard(userRepository);
    }

    /**
     * Возвращает количество вопросов, доступных для квиза.
     * Используется клиентом, чтобы подсказать пользователю допустимую длину квиза.
     *
     * @return количество доступных вопросов; 0, если вопросов нет
     */
    public int countOfAvailableQuestions() {
        return questionRepository.getCountOfAvailableQuestions();
    }

    /**
     * Начинает квиз для пользователя.
     *
     * @param telegramId идентификатор пользователя Telegram
     * @param count количество вопросов в квизе
     * @return true, если новая сессия создана; false, если у пользователя
     *         уже есть незавершённый квиз
     *
     * @throws IllegalArgumentException при нарушении входных ограничений
     *                                   или ошибках работы репозиториев
     * @throws NullPointerException при ошибках обработки данных зависимостей
     * @throws IllegalStateException при нарушении бизнес-ограничений
     *                               или некорректном состоянии зависимостей
     * @throws NoSuchElementException при ошибках работы репозиториев
     */
    public boolean start(long telegramId, int count)
    {
        return startQuiz.execute(telegramId, count);
    }

    /**
     * Возвращает представление текущего вопроса активной квиз-сессии.
     *
     * @param telegramId идентификатор пользователя Telegram
     * @return представление текущего вопроса
     *
     * @throws IllegalArgumentException при нарушении входных ограничений
     * @throws IllegalStateException при нарушении бизнес-ограничений
     *                               или отсутствии необходимой активной сессии
     */
    public QuestionView presentQuestion(long telegramId)
    {
        return getCurrentQuestionView.execute(telegramId);
    }

    /**
     * Закрепляет ответ пользователя на текущий вопрос квиза.
     *
     * @param telegramId идентификатор пользователя Telegram
     * @param questionId идентификатор вопроса
     * @param chosen множество выбранных ответов
     * @return результат проверки ответа
     *
     * @throws IllegalArgumentException при нарушении входных ограничений
     * @throws NullPointerException при некорректных входных данных
     * @throws IllegalStateException при нарушении бизнес-ограничений
     * @throws IndexOutOfBoundsException при некорректном обращении к спискам
     * @throws NoSuchElementException при ошибках работы репозитория
     */
    public AnswerQuestionResult answer(long telegramId, int questionId, Set<Integer> chosen)
    {
        return answerQuestion.execute(telegramId, questionId, chosen);
    }

    /**
     * Завершает квиз в статусе FINISHED.
     * Транзакция гарантирует атомарное сохранение результатов пользователя
     * и квиз-сессии: обе операции либо фиксируются вместе, либо откатываются.
     *
     * @param telegramId идентификатор пользователя Telegram
     * @return результат завершения квиза
     *
     * @throws IllegalArgumentException при нарушении входных ограничений
     *                                   или ошибках обработки данных репозитория
     * @throws IllegalStateException при нарушении бизнес-ограничений
     *                               или некорректном состоянии квиза
     * @throws NullPointerException при ошибках работы зависимостей
     * @throws NoSuchElementException при отсутствии необходимых данных
     */
    @Transactional
    public FinishQuizResult finish(long telegramId)
    {
        return finishQuiz.finish(telegramId);
    }

    /**
     * Завершает квиз в статусе ABORTED.
     * Гарантии транзакции см. в {@link #finish(long)}.
     *
     * @param telegramId идентификатор пользователя Telegram
     * @return результат завершения квиза
     *
     * @throws IllegalArgumentException при нарушении входных ограничений
     *                                   или ошибках обработки данных репозитория
     * @throws IllegalStateException при нарушении бизнес-ограничений
     *                               или некорректном состоянии квиза
     * @throws NullPointerException при ошибках работы зависимостей
     * @throws NoSuchElementException при отсутствии необходимых данных
     */
    @Transactional
    public FinishQuizResult abort(long telegramId)
    {
        return finishQuiz.abort(telegramId);
    }

    /**
     * Возвращает лидерборд после завершения квиза.
     *
     * @param telegramId идентификатор пользователя Telegram
     * @return список записей лидерборда
     *
     * @throws IllegalArgumentException при нарушении входных ограничений
     * @throws IllegalStateException при отсутствии необходимых данных лидерборда
     * @throws NullPointerException при ошибках обработки данных репозитория
     */
    public List<LeaderboardEntry> getLeaderBoard(long telegramId){
        return leaderBoard.getUsersPosition(telegramId);
    }
}