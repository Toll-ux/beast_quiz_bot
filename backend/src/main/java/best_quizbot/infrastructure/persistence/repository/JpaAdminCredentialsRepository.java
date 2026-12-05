package best_quizbot.infrastructure.persistence.repository;
import best_quizbot.application.port.AdminCredentialsRepository;
import best_quizbot.infrastructure.persistence.entity.AdminCredentialsEntity;
import best_quizbot.infrastructure.persistence.entity.UserEntity;
import best_quizbot.infrastructure.persistence.repository.springdata.SpringDataAdminRepository;
import best_quizbot.infrastructure.persistence.repository.springdata.SpringDataUserRepository;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;
import java.util.Optional;


@Primary
@Repository
public class JpaAdminCredentialsRepository implements AdminCredentialsRepository {

    private final SpringDataUserRepository userRepository;
    private final SpringDataAdminRepository adminCredentialsRepository;


    public JpaAdminCredentialsRepository(
            SpringDataUserRepository userRepository,
            SpringDataAdminRepository adminCredentialsRepository) {
        this.userRepository = userRepository;
        this.adminCredentialsRepository = adminCredentialsRepository;
    }


    /**Возвращает хеш пароля админа по его telegramId.
     * @return Optional.empty(), если юзера с таким telegramId нет, либо он не админ
     *         (нет строки в admin_credentials), либо пароль ещё не установлен (NULL)*/
    @Override
    public Optional<String> findPasswordHashByTelegramId(long telegramId) {
        return userRepository.findByTelegramId(telegramId)
                .flatMap(user -> adminCredentialsRepository.findById(user.getId()))
                .map(AdminCredentialsEntity::getPasswordHash);
    }


    /**Сохраняет уже посчитанный хеш пароля для админа.
     * @param passwordHash готовый хеш (например, bcrypt), не сырой пароль
     * @throws IllegalArgumentException если юзера с таким telegramId нет, либо у него
     *         нет строки в admin_credentials (т.е. он не админ)*/
    @Override
    public void savePasswordHash(long telegramId, String passwordHash) throws IllegalArgumentException {
        UserEntity user = userRepository.findByTelegramId(telegramId)
                .orElseThrow(() -> new IllegalArgumentException("User not found with telegramId: " + telegramId));
        AdminCredentialsEntity credentials = adminCredentialsRepository.findById(user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Admin credentials not found for telegramId: " + telegramId));
        credentials.setPasswordHash(passwordHash);
        adminCredentialsRepository.save(credentials);
    }
}