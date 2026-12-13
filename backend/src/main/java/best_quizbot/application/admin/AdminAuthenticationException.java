package best_quizbot.application.admin;

/**Unchecked — брошено, если telegramId+пароль (login) или токен (authenticate) не прошли проверку.
 * Не IllegalArgumentException/IllegalStateException специально: это не "плохой запрос" и не
 * "недопустимое состояние объекта", а отдельная причина для 401, которую контроллер должен
 * ловить отдельно от обычной доменной валидации.*/
public class AdminAuthenticationException extends RuntimeException {
    public AdminAuthenticationException(String s) {
        super(s);
    }
}
