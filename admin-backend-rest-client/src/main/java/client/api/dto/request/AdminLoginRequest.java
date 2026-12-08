package client.api.dto.request;

/**Тело запроса POST /admin/auth/login: telegramId + сырой (нехешированный) пароль.*/
public record AdminLoginRequest(long telegramId, String password) {}
