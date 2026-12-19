package best_quizbot.application.port;

import best_quizbot.domain.User;

import java.util.List;
import java.util.Optional;

public interface AdminUserRepository {
    /**CRUD operations for users*/

    /** @throws IllegalArgumentException если user == null */
    void createFakeUser(User user) throws IllegalArgumentException;

    /**
     * @param id db-id (первичный ключ в таблице users), а не telegramId —
     *           этим и отличается от поиска по telegramId: находит и фейковых юзеров,
     *           у которых telegramId == null
     * @return Optional.empty(), если юзера с таким id нет
     */
    Optional<AdminUserView> getUserById(long id);

    /** @return список всех юзеров (и реальных, и фейковых) вместе с их db-id*/
    List<AdminUserView> getAllUsers();

    /**
     * @param user db-id юзера, которого нужно обновить, и его новые данные.
     *             Юзер ищется по {@code user.id()}, telegramId не используется для поиска
     * @throws IllegalArgumentException если user == null, либо юзера с таким id в БД нет
     */
    void updateUser(AdminUserView user) throws IllegalArgumentException;

    /**
     * Архивирует юзера вместо физического удаления: строка остаётся в БД вместе
     * со своей историей, но перестаёт быть активной (см. {@link AdminUserView#archivedAt()}).
     *
     * @param userId db-id юзера, которого нужно архивировать
     * @throws IllegalArgumentException если юзера с таким id в БД нет
     */
    void archiveUserById(long userId) throws IllegalArgumentException;


    /**
     * Восстанавливает пользователя из архива по его db-id.
     *
     * @param userId db-id пользователя, которого нужно восстановить
     * @throws IllegalArgumentException если пользователя с таким id в БД нет
     */
    void restoreUserById(long userId) throws IllegalArgumentException;
}
