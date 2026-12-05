package best_quizbot.application.port;

import best_quizbot.domain.User;

import java.util.List;
import java.util.Optional;

public interface AdminUserRepository {
    /**CRUD operations for users*/

    /** @throws IllegalArgumentException если user == null */
    void createFakeUser(User user) throws IllegalArgumentException;

    Optional<User> getUserByTelegramId(long id);

    List<User> getAllUsers();

    /** @throws IllegalArgumentException если user == null, либо юзер с таким telegramId не найден */
    void updateUser(User user) throws IllegalArgumentException;

    /** @throws IllegalArgumentException если юзер с таким telegramId не найден */
    void deleteUser(long telegramId) throws IllegalArgumentException;
}
