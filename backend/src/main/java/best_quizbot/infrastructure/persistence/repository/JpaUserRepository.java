
package best_quizbot.infrastructure.persistence.repository;

import best_quizbot.application.LeaderboardEntry;
import best_quizbot.application.port.UserRepository;
import best_quizbot.domain.User;
import best_quizbot.infrastructure.persistence.entity.UserEntity;
import best_quizbot.infrastructure.persistence.mapper.UserMapper;
import best_quizbot.infrastructure.persistence.repository.springdata.SpringDataUserRepository;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

import static java.util.Comparator.comparingInt;

@Repository
@Primary
public class JpaUserRepository implements UserRepository {

    private final SpringDataUserRepository springDataRepo;
    private final UserMapper userMapper;

    public JpaUserRepository(
            SpringDataUserRepository springDataRepo,
            UserMapper userMapper) {
        this.springDataRepo = springDataRepo;
        this.userMapper = userMapper;
    }

    /**
     * Возвращает пользователя по его Telegram ID.
     * Optional.empty(), если пользователя с таким Telegram ID нет в базе данных.
     * @throws IllegalArgumentException если telegramId <=0;
     *                                  если не удалось преобразовать найденную сущность
     *                                  в доменный объект
     * @throws NullPointerException если найденная сущность равна null;
     *                              если username или nickname сущности равны null
     * @throws IllegalStateException при попытке назначить админу ADMIN
     */
    @Override
    public Optional<User> findUserByTelegramId(long telegramId) {
        if (telegramId <= 0) {
            throw new IllegalArgumentException("Telegram id must be positive");
        }

        return springDataRepo.findByTelegramId(telegramId)
                .map(userMapper::toDomain);
    }

    /**
     * Добавляет нового пользователя в БД.
     *
     * @throws IllegalStateException если пользователь уже существует
     * @throws IllegalArgumentException если user == null;
     *                                  если не удалось преобразовать пользователя в сущность
     */
    @Override
    @Transactional
    public void saveUserInfo(User user) {
        if (user == null) {
            throw new IllegalArgumentException("User cannot be null");
        }

        if (springDataRepo.existsByTelegramId(user.telegramId)) {
            throw new IllegalStateException(
                    "User with this id already exists");
        }

        UserEntity entity = userMapper.toEntity(user);
        springDataRepo.save(entity);
    }

    /**
     * Обновляет информацию о существующем пользователе.
     *
     * @throws NoSuchElementException если пользователя с таким идентификатором нет
     * @throws IllegalArgumentException если user или entity равны null;
     *                                  если не удалось обновить информацию сущности в БД
     */
    @Override
    @Transactional
    public void updateUserInfo(User user) {
        if (user == null)
            throw new IllegalArgumentException("User cannot be null");

        UserEntity entity = springDataRepo
                .findByTelegramId(user.telegramId)
                .orElseThrow(() ->
                        new NoSuchElementException("User with this id does not exist"));

        userMapper.updateEntity(user, entity);

        springDataRepo.save(entity);
    }

    /**
     * Возвращает информацию о первых 10 пользователях
     * с наибольшим количеством очков.
     * @throws IllegalArgumentException если при получении отсортированного списка
     *                                          не удалось преобразовать данные из БД
     * @throws IllegalStateException если при получении отсортированного списка
     *                                          не удалось преобразовать данные из БД
     * @throws NullPointerException если при получении отсортированного списка
     *                                          не удалось преобразовать данные из БД
     */
    @Override
    public List<LeaderboardEntry> findTopTen() {
        List<User> sortedUsers = getSortedUsers();

        List<LeaderboardEntry> result = new ArrayList<>();

        int limit = Math.min(10, sortedUsers.size());

        for (int i = 0; i < limit; i++) {
            User user = sortedUsers.get(i);

            result.add(new LeaderboardEntry(
                    i + 1,
                    user.getTotalScore(),
                    user.getNickname()
            ));
        }

        return result;
    }

    /**
     * Возвращает пользователя и его ближайших соседей
     * в таблице лидеров.
     * Если пользователя нет, возвращает пустой список.
     * @throws IllegalArgumentException если telegramId <=0;
     *                                  если при получении отсортированного списка
     *                                          не удалось преобразовать данные из БД
     * @throws IllegalStateException если при получении отсортированного списка
     *                                          не удалось преобразовать данные из БД
     * @throws NullPointerException если при получении отсортированного списка
     *                                          не удалось преобразовать данные из БД
     */
    @Override
    public List<LeaderboardEntry> findUserAndClosest(long telegramId) {
        if (telegramId <= 0) {
            throw new IllegalArgumentException(
                    "Telegram id must be positive");
        }

        List<User> sortedUsers = getSortedUsers();

        int userIndex = -1;

        for (int i = 0; i < sortedUsers.size(); i++) {
            if (Objects.equals(sortedUsers.get(i).telegramId, telegramId)) {
                userIndex = i;
                break;
            }
        }

        if (userIndex == -1) {
            return List.of();
        }

        List<LeaderboardEntry> result = new ArrayList<>();

        // Пользователь выше
        if (userIndex > 0) {
            User above = sortedUsers.get(userIndex - 1);

            result.add(new LeaderboardEntry(
                    userIndex,
                    above.getTotalScore(),
                    above.getNickname()
            ));
        }

        // Сам пользователь
        User user = sortedUsers.get(userIndex);

        result.add(new LeaderboardEntry(
                userIndex + 1,
                user.getTotalScore(),
                user.getNickname()
        ));

        // Пользователь ниже
        if (userIndex < sortedUsers.size() - 1) {
            User below = sortedUsers.get(userIndex + 1);

            result.add(new LeaderboardEntry(
                    userIndex + 2,
                    below.getTotalScore(),
                    below.getNickname()
            ));
        }

        return result;
    }

    /**
     * Получает всех пользователей из БД и сортирует их
     * по убыванию очков, затем по Telegram ID.
     *
     * @throws IllegalStateException при попытке назначить админу ADMIN
     * @throws IllegalArgumentException если данные entity не соответствуют ограничениям домена
     * @throws NullPointerException если entity == null если username или nickname null
     */
    private List<User> getSortedUsers() {
        return springDataRepo.findAll().stream()
                .map(userMapper::toDomain)
                .sorted(
                        comparingInt(User::getTotalScore)
                                .reversed()
                                .thenComparing(
                                        user -> user.telegramId,
                                        Comparator.nullsLast(Comparator.<Long>naturalOrder())
                                )
                )
                .toList();
    }
}
