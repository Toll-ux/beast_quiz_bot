package best_quizbot.application.port;

import best_quizbot.application.user.dto.LeaderboardEntry;
import best_quizbot.domain.User;

import java.util.List;
import java.util.Optional;


/**Application - интерфейс работы с БД юзеров, в том числе и leaderboard
 * Интерфейсы для работы с бекендом в best_quizbot.application, их имплементация в best_quizbot.infrastructure
 */
public interface UserRepository
{
    /**Возвращает Юзера из БД по его тгИД. Архивный пользователь считается отсутствующим
     * (Optional.empty()) - для квиза он как будто не существует, пока не "появится снова"
     * через {@link #saveUserInfo}.*/
    Optional<User> findUserByTelegramId(long telegramId);

    /**Предполагает, что активного (неархивного) юзера с этим telegramId нет в БД,
     * и сохраняет его данные в БД. Если по этому telegramId есть архивная запись
     * (пользователь "появился снова" после архивации), её данные удаляются,
     * а новые записываются взамен.*/
    void saveUserInfo(User user);

    /**Предполагает, что юзер уже есть в БД, новые данные юзера заменяют старые*/
    void updateUserInfo(User user);

    /** Возвращает первые 10 игроков
     * @return список игроков по порядку 0 = 1-ый и тд.
     * Места (int place) в LeaderboardEntry начинаются с 1
     */
    List<LeaderboardEntry> findTopTen();

    /**Возвращает список игроков от 1 до 3
     * @return игрок 0, первый над юзером, 1 юзер, 2 первый после юзера
     */
    List<LeaderboardEntry> findUserAndClosest(long telegramId);
}