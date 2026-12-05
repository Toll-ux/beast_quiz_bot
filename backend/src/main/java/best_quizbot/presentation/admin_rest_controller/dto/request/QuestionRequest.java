package best_quizbot.presentation.admin_rest_controller.dto.request;

import java.util.List;
import java.util.Set;

/**Используется и для create, и для update — id вопроса (при update) приходит отдельно,
 * из path variable, а не из тела.*/
public record QuestionRequest(
        String text,
        List<String> answers,
        Set<Integer> correctAnswerIndexes
) {}
