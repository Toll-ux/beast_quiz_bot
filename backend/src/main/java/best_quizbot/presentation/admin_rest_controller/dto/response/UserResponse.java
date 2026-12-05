package best_quizbot.presentation.admin_rest_controller.dto.response;

/**telegramId == null у фейкового юзера.*/
public record UserResponse(
        Long telegramId,
        String username,
        String nickname,
        int totalScore,
        boolean isAdmin,
        boolean isUserReal
) {}
