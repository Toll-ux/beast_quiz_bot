package best_quizbot.application;

import best_quizbot.application.port.QuestionRepository;
import best_quizbot.application.port.QuizRepository;
import best_quizbot.application.port.UserRepository;
import best_quizbot.domain.User;
import best_quizbot.domain.Question;
import best_quizbot.domain.Quiz;

import java.util.List;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.NoSuchElementException;
import java.util.Optional;

/**StartQuiz - отвечает за шаги (1) - (3) ReadMe (стартует сессию, получает вопросы для квиза)*/
public class StartQuiz
{
    /**userRepository - интерфейс репозитория юзера */
    private final UserRepository userRepository;
    /**questionRepository - интерфейс репозитория вопросов*/
    private final QuestionRepository questionRepository;
    /**quizRepository - интерфейс репозитория квизов*/
    private final QuizRepository quizRepository;
    /**clock - часы*/
    private final Clock clock;

    public StartQuiz(UserRepository userRepository, QuestionRepository questionRepository, QuizRepository quizRepository, Clock clock)
    {
        this.userRepository = userRepository;
        this.questionRepository = questionRepository;
        this.quizRepository = quizRepository;
        this.clock = clock;
    }
    /** Создаёт и сохраняет новый квиз с игровой сессией для пользователя.
     * Если у пользователя есть незавершённый квиз, новый не создаётся.
     *
     * @param telegramId - идентификатор пользователя Telegram
     * @param questionsCount - количество вопросов в новом квизе
     * @return true, если новая сессия создана и сохранена;
     *         false, если у пользователя уже есть незавершённый квиз
     * @throws IllegalArgumentException если telegramId некорректен;
     *                                  если не удалось достать пользователя из базы данных;
     *                                  если не удалось преобразовать нового пользователя в сущность
     *                                  если не удалось создать нового пользователя;
     *                                  если не удалось собрать список случайных вопросов;
     *                                  если запрошенное количество вопросов не положительное;
     *                                  если не удалось сохранить созданную сессию;
     *                                  если не удалось обновить или найти существующую сессию в БД
     * @throws NullPointerException если username или nickname
     *                              при создании нового пользователя равны null;
     *                              если не удалось сохранить созданную сессию;
     *                              если не удалось обновить или найти существующую сессию в БД
     * @throws IllegalStateException если список вопросов при создании нового Quiz
     *                                равен null или пуст;
     *                               если была попытка начать Quiz,
     *                                который НЕ в статусе NOT_STARTED;
     *                               при попытке назначить пользователю уже имеющийся статус
     *                                permissions;
     *                               при попытке сохранить существующего пользователя;
     *                               если не удалось сохранить созданную сессию;
     *                               если не удалось обновить существующую сессию в БД
     * @throws NoSuchElementException если не удалось сохранить созданную сессию;
     *                                если не удалось обновить или найти существующую сессию в БД
     */
    public boolean execute(long telegramId, int questionsCount)
    {
        if (telegramId <= 0)
            throw new IllegalArgumentException("Telegram id must be positive");

        // Проверяем, есть ли юзер в репозитории. Если нет - создаем
        Optional<User> maybeUser =
                userRepository.findUserByTelegramId(telegramId);
        if (maybeUser.isEmpty())
        {
            User newUser = new User(
                    telegramId,
                    "@Anonymous",
                    "Anonymous",
                    0
            );
            userRepository.saveUserInfo(newUser);
        }

        // Проверяем, есть ли у юзера незаконченный квиз. Если есть, новый не создаем
        Optional<QuizSession> maybeLastQuizSession =
                quizRepository.findQuizSessionByTelegramId(telegramId);
        if (maybeLastQuizSession.isPresent())
        {
            QuizSession lastQuizSession = maybeLastQuizSession.get();
            Quiz lastQuiz = lastQuizSession.quiz();
            // Если последний начатый квиз не закончен, используем его
            if (!(lastQuiz.isAborted() || lastQuiz.isFinished()))
            {
                // Если квиз не начат, начнем и обновим сессию
                if (lastQuiz.isDoingNothing()){
                    lastQuiz.start();
                    quizRepository.updateQuizSession(lastQuizSession);
                }
                // Новый квиз не создавали, так что возвращаем false;
                return false;
            }
        }

        if (questionsCount <=0)
        {
            throw new IllegalArgumentException("questionCount must be positive");
        }
        // ищем вопросы
        List<Question> questions =
                questionRepository.findRandomQuestions(questionsCount);
        if (questions == null || questions.isEmpty()) {
            throw new IllegalStateException("question list is empty");
        }

        // создаем квиз
        Quiz quiz = new Quiz(questions);
        quiz.start();

        // квиз + id юзера + id сессии -> сессия
        int sessionId = generateSessionId();
        LocalDateTime now = LocalDateTime.now(clock);
        QuizSession quizSession =
                new QuizSession(sessionId, telegramId, quiz, now);

        // сохраняем сессию
        quizRepository.saveQuizSession(quizSession);
        return true;
    }
    /**
     *
     * @return ид сессии
     * само по себе ид сессии не уникально, образует ключ (для поиска QuizSession) только в паре с telegramId
     */
    public int generateSessionId()
    {
        return (int) (
                (clock.millis() % Integer.MAX_VALUE) & 0x7FFFFFFF
        );
    }
}
