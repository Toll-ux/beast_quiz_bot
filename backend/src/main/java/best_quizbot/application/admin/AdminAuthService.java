package best_quizbot.application.admin;

import best_quizbot.application.port.AdminCredentialsRepository;
import best_quizbot.application.port.AdminSessionRepository;
import best_quizbot.domain.AdminCredentials;
import best_quizbot.domain.AdminSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Сервис аутентификации администратора: проверка telegramId+пароль, выдача и проверка
 * сессионного токена, logout. Не знает ничего про CRUD вопросов/юзеров — это AdminService.
 * AdminService зависит от этого сервиса
 */
@Service
public class AdminAuthService {

    /**Время жизни сессии и шаг скользящего окна. Задаётся свойством quizbot.admin.session-ttl*/
    private final Duration sessionTtl;

    private final AdminSessionRepository adminSessionRepo;
    private final AdminCredentialsRepository adminCredentialsRepo;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public AdminAuthService(
            AdminSessionRepository adminSessionRepo,
            AdminCredentialsRepository adminCredentialsRepo,
            PasswordEncoder passwordEncoder,
            Clock clock,
            @Value("${quizbot.admin.session-ttl}") Duration sessionTtl
    ) {
        this.adminSessionRepo = adminSessionRepo;
        this.adminCredentialsRepo = adminCredentialsRepo;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.sessionTtl = sessionTtl;
    }

    /**
     * Проверяет telegramId+пароль и, если они верны, создаёт новую сессию.
     *
     * @param telegramId telegramId админа
     * @param rawPassword сырой (не хешированный) пароль
     * @return токен новой сессии — клиент должен слать его в последующих запросах
     * @throws AdminAuthenticationException если telegramId не найден среди админов,
     *         пароль ещё не задан (null password_hash — см. setPassword) или пароль не совпал
     */
    public String login(long telegramId, String rawPassword) throws AdminAuthenticationException {
        AdminCredentials credentials = adminCredentialsRepo.findCredentialsByTelegramId(telegramId)
                .orElseThrow(() -> new AdminAuthenticationException("Cant find admin by telegramId"));

        if (credentials.getPasswordHash() == null) {
            throw new AdminAuthenticationException("Password is not set yet for this admin");
        }
        if (!passwordEncoder.matches(rawPassword, credentials.getPasswordHash())) {
            throw new AdminAuthenticationException("Password didnt match");
        }

        String token = UUID.randomUUID().toString();
        LocalDateTime expiresAt = LocalDateTime.now(clock).plus(sessionTtl);
        adminSessionRepo.createSession(new AdminSession(token, credentials.getUserId(), expiresAt));
        return token;
    }

    /**
     * Проверяет валидность токена сессии и продлевает её (скользящее окно — активный админ
     * не разлогинивается сам по себе, только по бездействию).
     *
     * @param token токен сессии
     * @return внутренний userId админа, которому принадлежит сессия
     * @throws AdminAuthenticationException если токена нет в базе, либо сессия истекла
     *         (в этом случае просроченная запись также удаляется)
     */
    public long authenticate(String token) throws AdminAuthenticationException {
        AdminSession session = adminSessionRepo.findByToken(token)
                .orElseThrow(() -> new AdminAuthenticationException("Invalid session"));

        if (session.isExpired(LocalDateTime.now(clock))) {
            adminSessionRepo.deleteSession(token);
            throw new AdminAuthenticationException("Session expired");
        }

        adminSessionRepo.extendSession(token, LocalDateTime.now(clock).plus(sessionTtl));
        return session.userId;
    }

    /**
     * Удаляет сессию (logout). Идемпотентно — если токена уже нет, ничего не происходит.
     *
     * @param token токен сессии, которую нужно завершить
     */
    public void logout(String token) {
        adminSessionRepo.deleteSession(token);
    }

    /**
     * Устанавливает пароль в первый раз, пока он ещё не задан (password_hash == null).
     * Авторизацией этого действия служит сам факт, что пароль не задан — отдельного токена
     * не требуется, поэтому вызвать может любой, кто знает telegramId. Это осознанный риск:
     * между promoteToAdmin и первым login есть окно, в которое кто угодно, узнавший telegramId
     * нового админа, может его "забрать" раньше.
     *
     * @param telegramId telegramId админа
     * @param rawPassword сырой пароль, будет хеширован перед сохранением
     * @throws AdminAuthenticationException если telegramId не найден среди админов,
     *         либо пароль уже был установлен ранее
     */
    public void setInitialPassword(long telegramId, String rawPassword) throws AdminAuthenticationException {
        if (rawPassword == null || rawPassword.isBlank())
            throw new AdminAuthenticationException("Can't handle such a stupidity");

        AdminCredentials credentials = adminCredentialsRepo.findCredentialsByTelegramId(telegramId)
                .orElseThrow(() -> new AdminAuthenticationException("Cant find admin by telegramId"));

        if (credentials.getPasswordHash() != null) {
            throw new AdminAuthenticationException("Password is already set for this admin");
        }

        adminCredentialsRepo.savePasswordHash(telegramId, passwordEncoder.encode(rawPassword));
    }
}
