package best_quizbot.infrastructure.persistence.repository;

import best_quizbot.application.port.AdminUserRepository;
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

    @Override
    public Optional<User> getUserByTelegramId(long id){
        Optional<UserEntity>  entity = springDataRepo.findByTelegramId(id);
        return Optional.ofNullable(userMapper.toDomain(entity.orElse(null)));
    }

    @Override
    public List<User> getAllUsers(){
        return springDataRepo.findAll().stream()
                .map(userMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void updateUser(User user) throws IllegalArgumentException{
        if (user == null)
            throw new IllegalArgumentException("User cannot be null");
        UserEntity userEntity = springDataRepo.findByTelegramId(user.telegramId)
                .orElseThrow(() -> new IllegalArgumentException("User with telegramId " + user.telegramId + " not found"));
        userMapper.updateEntity(user, userEntity);
        springDataRepo.save(userEntity);
    }

    @Override
    public void deleteUser(long telegramId) throws IllegalArgumentException{
        if (!springDataRepo.existsByTelegramId(telegramId))
            throw new IllegalArgumentException("User with telegramId " + telegramId + " not found");
        springDataRepo.deleteByTelegramId(telegramId);
    }
}
