package best_quizbot.presentation.admin_rest_controller.dto.request;

/**Тело запроса POST /admin/auth/set-password: работает только один раз, пока
 * password_hash этого админа ещё null (сразу после promoteToAdmin).*/
public record SetPasswordRequest(long telegramId, String password) {}
