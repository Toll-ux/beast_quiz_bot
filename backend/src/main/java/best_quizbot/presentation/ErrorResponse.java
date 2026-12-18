package best_quizbot.presentation;

public record ErrorResponse(
        String code,
        String message
) {}