package best_quizbot.application.admin;

import best_quizbot.application.port.AdminQuestionView;
import best_quizbot.application.port.AdminUserRepository;
import best_quizbot.application.port.AdminQuestionRepository;
import best_quizbot.application.port.AdminUserView;
import best_quizbot.domain.Question;
import best_quizbot.domain.User;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Сервис бизнес-операций админки: CRUD юзеров и вопросов.
 * Про bcrypt/токены сам не знает — перед каждой операцией делегирует проверку в
 * {@link AdminAuthService#authenticate(String)}.
 *
 * Важно: тесты к этому классу не нужны, потому что это фасад, который использует
 * уже протестированные методы
 */
@Service
public class AdminService {

    private final AdminUserRepository adminUserRepository;
    private final AdminQuestionRepository adminQuestionRepository;
    private final AdminAuthService adminAuth;

    /**
     * @param adminUserRepository репозиторий для операций с пользователями
     * @param adminQuestionRepository репозиторий для операций с вопросами
     * @param adminAuth сервис проверки токена сессии, вызывается перед каждой операцией
     */
    public AdminService(
            AdminUserRepository adminUserRepository,
            AdminQuestionRepository adminQuestionRepository,
            AdminAuthService adminAuth
    ) {
        this.adminUserRepository = adminUserRepository;
        this.adminQuestionRepository = adminQuestionRepository;
        this.adminAuth = adminAuth;
    }

    /**
     * Логин админа. Токен возвращается вызывающему (контроллеру), а не хранится здесь —
     * клиент сам обязан передавать его в каждый последующий вызов.
     *
     * @param telegramId telegramId админа
     * @param rawPassword сырой (не хешированный) пароль
     * @return токен новой сессии
     * @throws AdminAuthenticationException если telegramId не найден среди админов,
     *         пароль ещё не задан, либо не совпал
     */
    public String login(long telegramId, String rawPassword) throws AdminAuthenticationException {
        return adminAuth.login(telegramId, rawPassword);
    }

    /**
     * @param token токен сессии, которую нужно завершить
     */
    public void logout(String token) {
        adminAuth.logout(token);
    }

    /**
     * Устанавливает пароль в первый раз (пока password_hash == null у этого админа).
     * Без токена сессии — её ещё не может быть, раз пароль ещё не задан.
     *
     * @param telegramId telegramId админа
     * @param rawPassword новый пароль
     * @throws AdminAuthenticationException если telegramId не найден среди админов,
     *         либо пароль уже был установлен ранее
     */
    public void setInitialPassword(long telegramId, String rawPassword) throws AdminAuthenticationException {
        adminAuth.setInitialPassword(telegramId, rawPassword);
    }

    /**CRUD operations for users*/

    /**
     * @param token токен сессии вызывающего админа
     * @param user фейковый юзер для сохранения
     * @throws AdminAuthenticationException если token невалиден или просрочен
     * @throws IllegalArgumentException если user создается с полями, непредусмотренными доменом
     */
    public void saveFakeUser(String token, User user)
            throws AdminAuthenticationException, IllegalArgumentException{
        adminAuth.authenticate(token);
        adminUserRepository.createFakeUser(user);
    }

    /**
     * @param token токен сессии вызывающего админа
     * @param id db-id (первичный ключ в БД) искомого юзера, а не telegramId
     * @return Optional с юзером и его db-id, либо Optional.empty(), если юзера с таким id нет
     * @throws AdminAuthenticationException если token невалиден или просрочен
     */
    public Optional<AdminUserView> getUserById(String token, Long id) throws AdminAuthenticationException {
        adminAuth.authenticate(token);
        return adminUserRepository.getUserById(id);
    }

    /**
     * @param token токен сессии вызывающего админа
     * @return список всех юзеров (и реальных, и фейковых) вместе с их db-id
     * @throws AdminAuthenticationException если token невалиден или просрочен
     */
    public List<AdminUserView> getAllUsers(String token) throws AdminAuthenticationException {
        adminAuth.authenticate(token);
        return adminUserRepository.getAllUsers();
    }

    /**
     * @param token токен сессии вызывающего админа
     * @param user db-id юзера, которого нужно обновить, и его новые данные
     * @throws AdminAuthenticationException если token невалиден или просрочен
     * @throws IllegalArgumentException если user == null, либо юзера с таким id в БД нет
     */
    public void updateUser(String token, AdminUserView user)
            throws AdminAuthenticationException, IllegalArgumentException {
        adminAuth.authenticate(token);
        adminUserRepository.updateUser(user);
    }

    /**
     * @param token токен сессии вызывающего админа
     * @param id db-id юзера, которого нужно архивировать, а не telegramId
     * @throws AdminAuthenticationException если token невалиден или просрочен
     * @throws IllegalArgumentException если юзера с таким id в БД нет
     */
    public void archiveUser(String token, long id)
            throws AdminAuthenticationException, IllegalArgumentException {
        adminAuth.authenticate(token);
        adminUserRepository.archiveUserById(id);
    }

    /**
     * @param token токен сессии вызывающего админа
     * @param id db-id юзера, которого нужно восстановить из архива, а не telegramId
     * @throws AdminAuthenticationException если token невалиден или просрочен
     * @throws IllegalArgumentException если юзера с таким id в БД нет
     */
    public void restoreUser(String token, long id)
            throws AdminAuthenticationException, IllegalArgumentException {
        adminAuth.authenticate(token);
        adminUserRepository.restoreUserById(id);
    }

    /**CRUD operations for questions*/

    /**
     * @param token токен сессии вызывающего админа
     * @param question новый вопрос
     * @throws AdminAuthenticationException если token невалиден или просрочен
     * @throws IllegalArgumentException если вопроса с таким id нет
     */
    public void createQuestion(String token, Question question)
            throws AdminAuthenticationException, IllegalArgumentException {
        adminAuth.authenticate(token);
        adminQuestionRepository.createQuestion(question);
    }

    /**
     * @param token токен сессии вызывающего админа
     * @param question вопрос с обновлёнными данными (включая id)
     * @throws AdminAuthenticationException если token невалиден или просрочен
     * @throws IllegalArgumentException если вопроса с таким id нет
     */
    public void updateQuestion(String token, Question question)
            throws AdminAuthenticationException, IllegalArgumentException {
        adminAuth.authenticate(token);
        adminQuestionRepository.updateQuestion(question);
    }

    /**
     * @param token токен сессии вызывающего админа
     * @param questionId id вопроса, который нужно удалить
     * @throws AdminAuthenticationException если token невалиден или просрочен
     * @throws IllegalArgumentException если вопроса с таким id нет
     */
    public void archiveQuestion(String token, long questionId)
            throws AdminAuthenticationException, IllegalArgumentException {
        adminAuth.authenticate(token);
        adminQuestionRepository.archiveQuestion(questionId);
    }

    /**
     * Возвращает вопрос из архива: он снова начинает попадать в выдачу квиза.
     * Для уже активного вопроса вызов ничего не меняет.
     *
     * @param token токен сессии вызывающего админа
     * @param questionId id вопроса, который нужно восстановить
     * @throws AdminAuthenticationException если token невалиден или просрочен
     * @throws IllegalArgumentException если вопроса с таким id нет
     */
    public void restoreQuestion(String token, long questionId)
            throws AdminAuthenticationException, IllegalArgumentException{
        adminAuth.authenticate(token);
        adminQuestionRepository.restoreQuestion(questionId);
    }

    /**
     * @param token токен сессии вызывающего админа
     * @param questionId id искомого вопроса
     * @throws AdminAuthenticationException если token невалиден или просрочен
     * @throws IllegalArgumentException если вопроса с таким id нет
     */
    public AdminQuestionView getQuestion(String token, long questionId)
            throws AdminAuthenticationException, IllegalArgumentException {
        adminAuth.authenticate(token);
        return adminQuestionRepository.getQuestion(questionId);
    }

    /**
     * @param token токен сессии вызывающего админа
     * @throws AdminAuthenticationException если token невалиден или просрочен
     */
    public List<AdminQuestionView> getAllQuestions(String token) throws AdminAuthenticationException {
        adminAuth.authenticate(token);
        return adminQuestionRepository.getAllQuestions();
    }
}
