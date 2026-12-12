
package best_quizbot.infrastructure.persistence.mapper;

import best_quizbot.application.port.AdminView;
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

        entity.setTotalScore(user.getTotalScore());

        if (user.isUserAdmin()) {
            entity.becomeAdmin();
        }

        if (!user.isUserReal()) {
            entity.setUserReal(false);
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
                entity.getTotalScore(),
                entity.isUserReal()
        );

        if (entity.getPermissions() == UserPermissions.ADMIN) {
            user.becomeAdmin();
        }

        return user;
    }

    public void updateEntity(User user, UserEntity entity) throws IllegalArgumentException {
        if (user == null || entity == null)
            throw new IllegalArgumentException("User and Entity must not be null");

        entity.setUsername(user.getUsername());
        entity.setNickname(user.getNickname());
        entity.setTotalScore(user.getTotalScore());
        entity.setUserReal(user.isUserReal());

        if (user.isUserAdmin()) {
            entity.setPermissions(UserPermissions.ADMIN);
        } else {
            entity.setPermissions(UserPermissions.NORMAL_PLAYER);
        }

    }

    /**
     * Преобразует UserEntity из БД в {@link AdminView} — Domain User вместе с его db-id
     * (который User сам по себе не хранит).
     *
     * @return null, если entity == null (как и {@link #toDomain})
     */
    public AdminView toAdminView(UserEntity entity){
        if (entity == null)
            return null;

        return new AdminView(entity.getId(), toDomain(entity));
    }
}
