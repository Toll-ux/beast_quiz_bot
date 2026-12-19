package best_quizbot.application.port;

import best_quizbot.domain.User;

import java.time.LocalDateTime;

/**
 * Пара (db-id, User) для admin-слоя. {@link User} сам по себе не хранит свой первичный ключ
 * в БД, а фейковых юзеров (у которых {@code telegramId == null}) иначе, кроме как по этому id,
 * адресовать нельзя — поэтому admin-репозиторий и контроллер оперируют этой парой, а не голым User.
 *
 * @param id db-id (первичный ключ в таблице users), а не telegramId
 * @param user данные юзера
 */
public record AdminUserView(long id, User user, LocalDateTime archivedAt) {
}
