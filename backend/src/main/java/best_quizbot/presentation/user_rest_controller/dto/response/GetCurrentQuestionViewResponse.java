package best_quizbot.presentation.user_rest_controller.dto.response;

import java.util.List;

public record GetCurrentQuestionViewResponse(
        long questionId,
        String text,
        List<String> answers
) {}