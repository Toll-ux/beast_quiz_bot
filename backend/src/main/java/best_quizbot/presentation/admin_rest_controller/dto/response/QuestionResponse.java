package best_quizbot.presentation.admin_rest_controller.dto.response;

import java.util.List;
import java.util.Set;

public record QuestionResponse(
        int id,
        String text,
        List<String> answers,
        Set<Integer> correctAnswerIndexes
) {}
