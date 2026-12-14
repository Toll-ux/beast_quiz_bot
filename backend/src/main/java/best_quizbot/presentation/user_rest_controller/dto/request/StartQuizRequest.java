package best_quizbot.presentation.user_rest_controller.dto.request;

public record StartQuizRequest(
        long telegramId,
        int questionCount
) {}