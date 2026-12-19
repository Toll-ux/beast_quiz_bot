package best_quizbot.application.user;

import best_quizbot.application.port.UserRepository;
import best_quizbot.application.user.dto.LeaderboardEntry;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**Класс лидерборд - часть app, нужен, чтобы возвращать лидерборд*/
public class LeaderBoard {

    private final UserRepository userRepository;

    /**Конструктор класса
     *
     * @param userRepository инфраструктура для лидерборда
     */
    public LeaderBoard(UserRepository userRepository){
        this.userRepository = userRepository;
    }

    /**
     * Возвращает отсортированный список лидеров: топ-10 игроков
     * и ближайшее окружение пользователя в лидерборде.
     *
     * @param telegramId идентификатор пользователя Telegram
     * @return объединённый список записей лидерборда
     *
     * @throws IllegalArgumentException при нарушении входных ограничений
     * @throws IllegalStateException при отсутствии необходимых данных лидерборда
     * @throws NullPointerException при ошибках обработки данных репозитория
     */
    public  List<LeaderboardEntry> getUsersPosition(long telegramId){
        // топ 10
        List<LeaderboardEntry> topTen = userRepository.findTopTen();
        // не пустой ли он
        if (topTen.isEmpty())
            throw new IllegalStateException("Leaderboard data is missing or database is empty");
        // кусок у юзера
        List<LeaderboardEntry> usersSlice = userRepository.findUserAndClosest(telegramId);
        // не пустой ли он
        if (usersSlice.isEmpty())
            throw new IllegalStateException("User slice data is missing or database is empty");

        //LinkedHashSet оставляет порядок юзеров и при добавлении исключает лишних, ка множество
        Set<LeaderboardEntry> combinedSet = new LinkedHashSet<>(topTen);
        combinedSet.addAll(usersSlice);
        return new ArrayList<>(combinedSet);
    }

}
