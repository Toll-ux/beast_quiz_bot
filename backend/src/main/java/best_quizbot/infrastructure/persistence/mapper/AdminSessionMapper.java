package best_quizbot.infrastructure.persistence.mapper;

import best_quizbot.domain.AdminSession;
import best_quizbot.infrastructure.persistence.entity.AdminSessionEntity;
import best_quizbot.infrastructure.persistence.entity.UserEntity;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class AdminSessionMapper {

    /**
     * Преобразует сущность сессии администратора из базы данных в доменную модель.
     *
     * @param entity сущность сессии администратора
     * @return domain доменная модель сессии администратора
     */
    public AdminSession toDomain(AdminSessionEntity entity) {
        if (entity == null) {
            return null;
        }
        return new AdminSession(entity.getToken(), entity.getUser().getId(), entity.getExpiresAt());
    }

    /**
     * Создаёт сущность сессии для сохранения в базе данных.
     * UserEntity передаётся отдельно, т.к. маппер не ходит в базу за юзером по id —
     * это ответственность репозитория.
     *
     * @param token токен сессии
     * @param user сущность юзера, которому принадлежит сессия
     * @param expiresAt момент истечения сессии
     * @return entity сущность AdminSessionEntity
     */
    public AdminSessionEntity toEntity(String token, UserEntity user, LocalDateTime expiresAt) {
        if (token == null || user == null || expiresAt == null) {
            return null;
        }
        return new AdminSessionEntity(token, user, expiresAt);
    }
}
