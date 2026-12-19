package best_quizbot.application.user;

import best_quizbot.application.port.QuizRepository;
import best_quizbot.application.port.UserRepository;
import best_quizbot.application.user.dto.FinishQuizResult;
import best_quizbot.application.user.dto.QuizSession;
import best_quizbot.domain.Quiz;
import best_quizbot.domain.User;

import java.util.NoSuchElementException;

public class FinishQuiz
{
    /* Интерфейс репозиториев, в которых хранятся данные о квизах, юзерах и о лидерборде*/
    private final QuizRepository quizRepository;
    private final UserRepository userRepository;
    /* Конструктор объекта FinishQuiz по конкретным интерфейсам репозиториев */
    public FinishQuiz(QuizRepository quizRepository,
        UserRepository userRepository)
    {
        this.quizRepository = quizRepository;
        this.userRepository = userRepository;
    }

    /**
     * Завершает квиз-сессию пользователя и сохраняет результаты
     * в репозиториях пользователя и лидерборда.
     *
     * @param telegramId идентификатор пользователя Telegram
     * @return результат завершения квиза
     *
     * @throws IllegalArgumentException при нарушении входных ограничений
     *                                  или ошибках обработки данных репозитория
     * @throws IllegalStateException при нарушении бизнес-ограничений
     *                               или некорректном состоянии квиза
     * @throws NullPointerException при ошибках работы зависимостей
     * @throws NoSuchElementException при отсутствии необходимых данных
     */
    public FinishQuizResult finish(long telegramId)
    {
        if (telegramId <= 0)
            throw new IllegalArgumentException("Telegram id must be positive");

        QuizSession session = quizRepository.findQuizSessionByTelegramId(telegramId)
            .orElseThrow( () -> new IllegalStateException("No active quiz for user with tg id: " + telegramId) );
        
        Quiz quiz = session.quiz();

        if (quiz.getScore() >= 0)
        {
            try {
                quiz.finish();
            } catch (IllegalStateException ignored){
                // Если повторно завершаем квиз, ничего не сохраняем в репозиториях
                return new FinishQuizResult(
                        session.sessionId(),
                        0,
                        0
                );
            }
        } else {
            throw new IllegalStateException("Quiz score cannot be negative");
        }

        return persistAndReport(session, quiz);
    }

    /**
     * Прерывает квиз-сессию пользователя и сохраняет результаты
     * в репозиториях пользователя и лидерборда.
     *
     * @param telegramId идентификатор пользователя Telegram
     * @return результат прерывания квиза
     *
     * @throws IllegalArgumentException при нарушении входных ограничений
     *                                  или ошибках обработки данных репозитория
     * @throws IllegalStateException при нарушении бизнес-ограничений
     *                               или некорректном состоянии квиза
     * @throws NullPointerException при ошибках работы зависимостей
     * @throws NoSuchElementException при отсутствии необходимых данных
     */
    public FinishQuizResult abort(long telegramId)
    {
        if (telegramId <= 0)
            throw new IllegalArgumentException("Telegram id must be positive");

        QuizSession session = quizRepository.findQuizSessionByTelegramId(telegramId)
            .orElseThrow( () -> new IllegalStateException("No active quiz for user with tg id: " + telegramId) );
        
        Quiz quiz = session.quiz();
        if (quiz.getScore() >= 0) {
            try {
                quiz.abort();
            } catch (IllegalStateException ignored) {
                // Если повторно абортим квиз, ничего не сохраняем в репозиториях
                return new FinishQuizResult(
                        session.sessionId(),
                        0,
                        0
                );
            }
        } else {
            throw new IllegalStateException("Quiz score cannot be negative");
        }

        return persistAndReport(session, quiz);
    }

    /**
     * Сохраняет результаты квиза и обновляет суммарные очки пользователя
     * в репозиториях.
     *
     * @param session квиз-сессия пользователя
     * @param quiz квиз
     * @return идентификатор сессии, счёт квиза и суммарный счёт пользователя
     *
     * @throws NoSuchElementException при отсутствии необходимых данных
     * @throws IllegalStateException при нарушении бизнес-ограничений
     *                               или некорректном состоянии зависимостей
     * @throws NullPointerException при ошибках обработки данных зависимостей
     * @throws IllegalArgumentException при нарушении входных ограничений
     *                                  или ошибках обработки данных репозитория
     */
    private FinishQuizResult persistAndReport(QuizSession session, Quiz quiz)
    {
        int score = quiz.getScore();

        // Ищем юзера
        User user = userRepository.findUserByTelegramId(session.telegramId())
            .orElseThrow(() -> new IllegalStateException("User not found"));
        
        // Сохраняем данные об очках юзера в userRepository
        user.updateTotalScore(score);
        userRepository.updateUserInfo(user);

        // Сохраняем результат сессии
        quizRepository.updateQuizSession(session);

        return new FinishQuizResult(
            session.sessionId(),
            score,
            user.getTotalScore()
        );
    }
}