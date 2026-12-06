package best_quizbot.infrastructure.persistence.repository;

import best_quizbot.application.port.AdminSessionRepository;
import best_quizbot.domain.AdminSession;
import best_quizbot.infrastructure.persistence.entity.AdminCredentialsEntity;
import best_quizbot.infrastructure.persistence.entity.AdminSessionEntity;
import best_quizbot.infrastructure.persistence.entity.UserEntity;
import best_quizbot.infrastructure.persistence.mapper.AdminSessionMapper;
import best_quizbot.infrastructure.persistence.repository.springdata.SpringDataAdminSessionRepository;
import best_quizbot.infrastructure.persistence.repository.springdata.SpringDataUserRepository;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

/**JPA-реализация {@link AdminSessionRepository}.*/
@Primary
@Repository
public class JpaAdminSessionRepository implements AdminSessionRepository {

    private final SpringDataUserRepository userRepository;
    private final AdminSessionMapper adminSessionMapper;
    private final SpringDataAdminSessionRepository adminSessionRepository;

    public JpaAdminSessionRepository(
            SpringDataUserRepository userRepository,
            AdminSessionMapper adminSessionMapper,
            SpringDataAdminSessionRepository adminSessionRepository){
        this.userRepository = userRepository;
        this.adminSessionMapper = adminSessionMapper;
        this.adminSessionRepository = adminSessionRepository;
    }


    /**Создаёт новую сессию (вызывается при успешном login)
     * @throws IllegalArgumentException если userId не существует среди юзеров*/
    @Override
    public void createSession(AdminSession session) throws IllegalArgumentException{
        UserEntity userEntity = userRepository.findById(session.userId)
                .orElseThrow(() -> new IllegalArgumentException("User does not found by userId"));
        AdminSessionEntity entity =  adminSessionMapper.toEntity(session.token, userEntity,  session.expiresAt);
        adminSessionRepository.save(entity);
    }

    /**Ищет сессию по токену, независимо от того, истекла она или нет —
     * решение о просрочке принимает вызывающий сервис, не репозиторий*/
    @Override
    public Optional<AdminSession> findByToken(String token){
        return adminSessionRepository.findByToken(token)
                .map(adminSessionMapper::toDomain);
    }

    /**Сдвигает время жизни сессии вперёд (скользящее окно)
     * @throws IllegalArgumentException если сессии с таким токеном нет*/
    @Override
    public void extendSession(String token, LocalDateTime newExpiresAt) throws IllegalArgumentException{
        AdminSessionEntity entity = adminSessionRepository.findByToken(token)
                .orElseThrow(() -> new IllegalArgumentException("No session with such token"));
        entity.setExpiresAt(newExpiresAt);
        adminSessionRepository.save(entity);
    }

    /**Удаляет сессию (logout или чистка просроченной записи).
     * Идемпотентно — не бросает, если сессии уже нет*/
    @Override
    public void deleteSession(String token){
        adminSessionRepository.deleteAllByToken(token);
    }
}
