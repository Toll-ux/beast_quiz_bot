package best_quizbot.presentation.user_rest_controller.dto.response;

public record ErrorResponse(
        String code,
        String message
) {}