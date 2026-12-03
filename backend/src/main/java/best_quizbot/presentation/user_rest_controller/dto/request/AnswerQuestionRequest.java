package best_quizbot.presentation.user_rest_controller.dto.request;

import java.util.Set;

public record AnswerQuestionRequest(
        long telegramId,
        int questionId,
        Set<Integer> chosen
) {}