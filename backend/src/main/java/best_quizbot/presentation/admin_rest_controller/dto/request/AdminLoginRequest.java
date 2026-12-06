package best_quizbot.presentation.admin_rest_controller.dto.request;

/**Тело запроса POST /admin/auth/login: telegramId + сырой (нехешированный) пароль.*/
public record AdminLoginRequest(long telegramId, String password) {}
