package best_quizbot.application.port;

import best_quizbot.domain.AdminCredentials;

import java.util.Optional;

/**Персистентность хеша пароля администратора (таблица admin_credentials).
 * Хеширование и сверка пароля с сырым текстом — не ответственность этого слоя,
 * этим занимается сервис через PasswordEncoder; сюда приходит и отсюда отдаётся уже готовый хеш.*/
public interface AdminCredentialsRepository {

    /**Возвращает сохранённые credentials админа (хеш пароля + внутренний userId) по его telegramId.
     * Нужен именно userId, а не хеш в одиночку — сервису нечем будет создать AdminSession без него.
     * @return Optional.empty(), если юзера с таким telegramId нет, либо он не админ
     *         (нет строки в admin_credentials). passwordHash внутри может быть null,
     *         если пароль ещё не установлен — это отдельный случай, не "пустой результат"*/
    Optional<AdminCredentials> findCredentialsByTelegramId(long telegramId);

    /**Сохраняет уже посчитанный хеш пароля для админа.
     * @param passwordHash готовый хеш (например, bcrypt), не сырой пароль
     * @throws IllegalArgumentException если юзера с таким telegramId нет, либо у него
     *         нет строки в admin_credentials (т.е. он не админ)*/
    void savePasswordHash(long telegramId, String passwordHash) throws IllegalArgumentException;
}