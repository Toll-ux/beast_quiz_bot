package best_quizbot.presentation.user_rest_controller.dto.response;

import java.util.Set;

public record AnswerQuestionResponse(
        boolean correct,
        Set<Integer> correctAnswers,
        int currentScore,
        boolean finished
) {}