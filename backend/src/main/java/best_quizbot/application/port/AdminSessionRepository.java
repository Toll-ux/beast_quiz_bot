package best_quizbot.application.port;

import best_quizbot.domain.AdminSession;

import java.time.LocalDateTime;
import java.util.Optional;

public interface AdminSessionRepository {

    /**Создаёт новую сессию (вызывается при успешном login)
     * @throws IllegalArgumentException если userId не существует среди юзеров*/
    void createSession(AdminSession session) throws IllegalArgumentException;

    /**Ищет сессию по токену, независимо от того, истекла она или нет —
     * решение о просрочке принимает вызывающий сервис, не репозиторий*/
    Optional<AdminSession> findByToken(String token);

    /**Сдвигает время жизни сессии вперёд (скользящее окно)
     * @throws IllegalArgumentException если сессии с таким токеном нет*/
    void extendSession(String token, LocalDateTime newExpiresAt) throws IllegalArgumentException;

    /**Удаляет сессию (logout или чистка просроченной записи).
     * Идемпотентно — не бросает, если сессии уже нет*/
    void deleteSession(String token);
}