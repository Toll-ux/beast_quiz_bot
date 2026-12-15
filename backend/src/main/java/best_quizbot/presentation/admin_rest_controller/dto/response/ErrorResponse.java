package best_quizbot.presentation.admin_rest_controller.dto.response;

/**Тело ответа на ошибку (400/401). У /login и /set-password message специально дженерик
 * (не раскрывает причину) — см. javadoc AdminAuthController, анти-enumeration.*/
public record ErrorResponse(String message) {}
