package best_quizbot.infrastructure.persistence.repository;

import best_quizbot.application.port.AdminUserRepository;
import best_quizbot.application.port.AdminUserView;
import best_quizbot.domain.User;
import best_quizbot.infrastructure.persistence.entity.UserEntity;
import best_quizbot.infrastructure.persistence.mapper.UserMapper;
import best_quizbot.infrastructure.persistence.repository.springdata.SpringDataUserRepository;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

import java.time.Clock;
import java.time.LocalDateTime;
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
    private final Clock clock;

    public JpaAdminUserRepository(
            SpringDataUserRepository springDataRepo,
            UserMapper userMapper,
            Clock clock) {
        this.springDataRepo = springDataRepo;
        this.userMapper = userMapper;
        this.clock = clock;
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
     * Архивирует юзера по db-id, а не по telegramId: строка остаётся в БД вместе со своей
     * историей (quiz_sessions и т.д.), но перестаёт быть активной.
     *
     * @throws IllegalArgumentException если юзера с таким id в БД нет
     */
    @Override
    public void archiveUserById(long userId) throws IllegalArgumentException{
        UserEntity entity = springDataRepo.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User with id in db " + userId + " not found"));
        entity.archive(LocalDateTime.now(clock));
        springDataRepo.save(entity);
    }

    /**
     * Возвращает юзера из архива — операция, обратная {@link #archiveUserById(long)}.
     * Для активного юзера вызов ничего не меняет.
     *
     * @throws IllegalArgumentException если юзера с таким id в БД нет
     */
    @Override
    public void restoreUserById(long userId) throws IllegalArgumentException{
        UserEntity userEntity = springDataRepo.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User with id in db " + userId + " not found"));
        userEntity.restore();
        springDataRepo.save(userEntity);
    }
}
