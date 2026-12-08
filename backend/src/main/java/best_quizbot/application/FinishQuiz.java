package best_quizbot.application;

import best_quizbot.application.port.QuizRepository;
import best_quizbot.application.port.UserRepository;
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
     * finish - метод, который завершает квиз-сессию юзера со статусом квиза finished
     * @param telegramId - тг id юзера
     * @return сохраняет информацию в leaderboard- и user- репозитории
     * @throws NullPointerException если не удалось найти сессию
     * @throws IllegalArgumentException если не удалось найти сессию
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
     * abort - метод, который завершает квиз-сессию юзера со статусом квиза abort
     * @param telegramId - тг id юзера
     * @return сохраняет информацию в leaderboard- и user- репозитории
     * @throws NullPointerException если не удалось найти сессию
     * @throws IllegalArgumentException если не удалось найти сессию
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
     * persistAndReport - метод, отвечающий за отправку данных об очках юзера в репозитории
     * @param session - Квиз-сессия юзера
     * @param quiz - квиз
     * @return FinishQuizResult - id сессии, счет квиза, счет очков юзера
     * @throws NoSuchElementException если пользователя с таким идентификатором нет в БД или
     *                                  сессии, привязанной к нему, не существует
     * @throws IllegalStateException если пользователь не найден;
     *                               при попытке назначить админу ADMIN;
     *                               если не удалось обновить сессию в БД;
     *  @throws NullPointerException если найденная сущность равна null;
     *                               если username или nickname сущности равны null;
     *                               если не удалось обновить сессию в БД
     * @throws IllegalArgumentException если score за сессию < 0;
     *                                  если telegramId <=0;
     *                                  если не удалось преобразовать найденную сущность в доменный объект;
     *                                  если не удалось обновить информацию в БД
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