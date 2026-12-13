package best_quizbot.presentation.user_rest_controller.dto.response;

public record LeaderboardResponseEntry(
        int place,
        int score,
        String nickname
) {}