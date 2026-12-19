
package best_quizbot.infrastructure.persistence.mapper;

import best_quizbot.application.port.AdminUserView;
import best_quizbot.domain.User;
import best_quizbot.domain.UserPermissions;
import best_quizbot.infrastructure.persistence.entity.UserEntity;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class UserMapper {

    /**
     * Преобразует Domain User в UserEntity для сохранения в БД.
     * @param user - доменный объект пользователя
     * @throws IllegalArgumentException если была попытка сделать админа админом;
     *                                  если у user totalScore < 0;
     *                                  если не удалось установить nickname или username
     *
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
     * @throws IllegalStateException при попытке назначить админу ADMIN
     * @throws IllegalArgumentException если данные entity не соответствуют ограничениям домена
     * @throws NullPointerException если entity == null
     *                              если username или nickname null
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

    /** Обновляет данные пользователя в БД
     *
     * @param user - доменный объект пользователя
     * @param entity - сущность пользователя
     * @throws IllegalArgumentException если user или entity равны null;
     *                                  если не удалось установить permissions;
     *                                  если totalScore < 0;
     *                                  если nickname пустой или равен null;
     *                                  если username == null;
     *                                  если username НЕ начинается с "@"
     */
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
     * Преобразует UserEntity из БД в Domain User для выдачи в квизе (не для админки) -
     * так же, как {@link #toDomain}, но архивный пользователь считается отсутствующим:
     * при повторном появлении (тот же telegramId) его данные должны быть стёрты и
     * записаны заново, а не отданы как есть (см. JpaUserRepository.saveUserInfo).
     *
     * @return Optional.empty(), если entity == null или пользователь архивирован
     */
    public Optional<User> toActiveDomain(UserEntity entity) {
        if (entity == null || entity.isArchived())
            return Optional.empty();

        return Optional.of(toDomain(entity));
    }

    /**
     * Преобразует UserEntity из БД в {@link AdminUserView} — Domain User вместе с его db-id
     * (который User сам по себе не хранит).
     *
     * @return null, если entity == null (как и {@link #toDomain})
     */
    public AdminUserView toAdminView(UserEntity entity){
        if (entity == null)
            return null;

        return new AdminUserView(entity.getId(), toDomain(entity), entity.getArchivedAt());
    }
}
