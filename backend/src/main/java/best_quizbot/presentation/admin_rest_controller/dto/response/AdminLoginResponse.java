package best_quizbot.presentation.admin_rest_controller.dto.response;

/**Ответ на успешный login — клиент должен слать этот token в заголовке
 * Authorization: Bearer &lt;token&gt; во всех последующих запросах к /admin/**.*/
public record AdminLoginResponse(String token) {}
