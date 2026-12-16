package client.api.dto.response;

import java.util.List;
import java.util.Set;

/**Ответ на GET /admin/questions[/{id}].*/
public record QuestionResponse(
        int id,
        String text,
        List<String> answers,
        Set<Integer> correctAnswerIndexes,
        String archivedAt
) {}
