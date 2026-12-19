package best_quizbot.presentation.admin_rest_controller.dto.response;

import java.time.LocalDateTime;

/**
 * @param userId db-id юзера (первичный ключ в БД) — используется для адресации
 *               в GET/PUT/DELETE /admin/users/{id}, в том числе для фейковых юзеров,
 *               у которых telegramId == null
 * @param telegramId null у фейкового юзера
 */
public record UserResponse(
        long userId,
        Long telegramId,
        String username,
        String nickname,
        int totalScore,
        boolean isAdmin,
        boolean isUserReal,
        String archivedAt
) {}
