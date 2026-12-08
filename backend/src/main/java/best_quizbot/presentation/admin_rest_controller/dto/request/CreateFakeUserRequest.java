package best_quizbot.presentation.admin_rest_controller.dto.request;

/**telegramId и isUserReal сюда не входят специально — фейковый юзер всегда
 * telegramId == null, isUserReal == false, это решает сервис, не клиент.*/
public record CreateFakeUserRequest(String username, String nickname, int totalScore) {}
