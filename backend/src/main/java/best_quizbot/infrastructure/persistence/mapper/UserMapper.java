
package best_quizbot.infrastructure.persistence.mapper;

import best_quizbot.domain.User;
import best_quizbot.domain.UserPermissions;
import best_quizbot.infrastructure.persistence.entity.UserEntity;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    /**
     * Преобразует Domain User в UserEntity для сохранения в БД.
     */
    public UserEntity toEntity(User user) {
        if (user == null)
            return null;

        UserEntity entity = new UserEntity(
                user.telegramId
        );

        if (!user.getUsername().isEmpty()) {
            entity.setUsername(user.getUsername());
        }

        if (!user.getNickname().isEmpty()) {
            entity.setNickname(user.getNickname());
        }

        entity.updateTotalScore(user.getTotalScore());

        if (user.isUserAdmin()) {
            entity.becomeAdmin();
        }

        return entity;
    }

    /**
     * Преобразует UserEntity из БД в Domain User.
     */
    public User toDomain(UserEntity entity) {
        if (entity == null)
            return null;

        User user = new User(
                entity.getTelegram_id(),
                entity.getUsername(),
                entity.getNickname(),
                entity.getTotalScore()
        );

        if (entity.getPermissions() == UserPermissions.ADMIN) {
            user.becomeAdmin();
        }

        return user;
    }
}
