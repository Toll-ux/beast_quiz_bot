package best_quizbot.presentation.admin_rest_controller.dto.request;

public record SetPasswordRequest(long telegramId, String password) {}
