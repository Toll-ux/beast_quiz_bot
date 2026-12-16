package best_quizbot.infrastructure.persistence.repository;

import best_quizbot.application.port.AdminUserRepository;
import best_quizbot.application.port.AdminUserView;
import best_quizbot.domain.User;
import best_quizbot.infrastructure.persistence.entity.UserEntity;
import best_quizbot.infrastructure.persistence.mapper.UserMapper;
import best_quizbot.infrastructure.persistence.repository.springdata.SpringDataUserRepository;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**JPA-реализация {@link AdminUserRepository} поверх {@link SpringDataUserRepository} —
 * та же таблица users, что и у обычного (не-админского) UserRepository.*/
@Primary
@Repository
public class JpaAdminUserRepository implements AdminUserRepository {

    private final SpringDataUserRepository springDataRepo;
    private final UserMapper userMapper;

    public JpaAdminUserRepository(
            SpringDataUserRepository springDataRepo,
            UserMapper userMapper) {
        this.springDataRepo = springDataRepo;
        this.userMapper = userMapper;
    }


    @Override
    public void createFakeUser(User user) throws IllegalArgumentException{
        if (user == null)
            throw new IllegalArgumentException("User cannot be null");
        /// (который сам конструирует fake User и не даёт вызывающему выбрать telegramId/isUserReal):
        /// этот метод обязан создавать только фейковых юзеров
        if (user.telegramId != null || user.isUserReal())
            throw new IllegalArgumentException("createFakeUser can only create a fake user: telegramId must be null and isUserReal must be false");
        UserEntity entity = userMapper.toEntity(user);
        springDataRepo.save(entity);
    }

    /**
     * Ищет юзера по db-id (первичному ключу в БД), а не по telegramId — так находится
     * и фейковый юзер, у которого telegramId == null.
     *
     * @return Optional.empty(), если юзера с таким id нет
     */
    @Override
    public Optional<AdminUserView> getUserById(long id){
        Optional<UserEntity>  entity = springDataRepo.findById(id);
        return Optional.ofNullable(userMapper.toAdminView(entity.orElse(null)));
    }

    /**
     * Возвращает всех юзеров — и реальных, и фейковых — вместе с их db-id.
     */
    @Override
    public List<AdminUserView> getAllUsers(){
        return springDataRepo.findAll().stream()
                .map(userMapper::toAdminView)
                .collect(Collectors.toList());
    }

    /**
     * Обновляет юзера, найденного по {@code user.id()} (db-id); telegramId для поиска
     * не используется и этим методом не меняется.
     *
     * @throws IllegalArgumentException если user == null, либо юзера с таким id в БД нет
     */
    @Override
    public void updateUser(AdminUserView user) throws IllegalArgumentException{
        if (user == null)
            throw new IllegalArgumentException("User cannot be null");
        UserEntity userEntity = springDataRepo.findById(user.id())
                .orElseThrow(() -> new IllegalArgumentException("User with id in db " + user.id() + " not found"));
        userMapper.updateEntity(user.user(), userEntity);
        springDataRepo.save(userEntity);
    }

    /**
     * Удаляет юзера по db-id, а не по telegramId.
     *
     * @throws IllegalArgumentException если юзера с таким id в БД нет
     */
    @Override
    public void deleteUserById(long userId) throws IllegalArgumentException{
        if (!springDataRepo.existsById(userId))
            throw new IllegalArgumentException("User with id in db " + userId + " not found");
        springDataRepo.deleteById(userId);
    }
}
