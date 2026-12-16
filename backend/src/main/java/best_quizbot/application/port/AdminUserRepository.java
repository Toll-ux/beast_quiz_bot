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
     * @param userId db-id юзера, которого нужно удалить
     * @throws IllegalArgumentException если юзера с таким id в БД нет
     */
    void deleteUserById(long userId) throws IllegalArgumentException;
}
