package best_quizbot.presentation.admin_rest_controller;

import best_quizbot.application.admin.AdminAuthenticationException;

/**Общий разбор заголовка "Authorization: Bearer &lt;token&gt;" для всех admin-контроллеров.*/
final class AdminAuthHeader {

    private AdminAuthHeader() {}

    private static final String PREFIX = "Bearer ";

    /**
     * @param authorizationHeader значение заголовка Authorization целиком
     * @return сам токен сессии, без префикса "Bearer "
     * @throws AdminAuthenticationException если заголовок отсутствует или не начинается с "Bearer "
     */
    static String extractToken(String authorizationHeader) throws AdminAuthenticationException {
        if (authorizationHeader == null || !authorizationHeader.startsWith(PREFIX))
            throw new AdminAuthenticationException("Missing or malformed Authorization header");
        return authorizationHeader.substring(PREFIX.length());
    }
}
