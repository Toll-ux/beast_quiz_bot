package best_quizbot.presentation.admin_rest_controller.dto.request;

/**Полная замена данных юзера (как и UserRepository.updateUserInfo) — не частичный patch.*/
public record UpdateUserRequest(
        String username,
        String nickname,
        int totalScore,
        boolean isAdmin,
        boolean isUserReal
) {}
