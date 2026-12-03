package best_quizbot.presentation.user_rest_controller.dto.response;

public record FinishQuizResponse(
        long sessionId,
        int quizScore,
        int userTotalScore
) {}