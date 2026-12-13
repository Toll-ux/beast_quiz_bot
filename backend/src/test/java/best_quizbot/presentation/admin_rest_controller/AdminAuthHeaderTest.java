package best_quizbot.presentation.admin_rest_controller;

import best_quizbot.application.admin.AdminAuthenticationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AdminAuthHeaderTest {


    @DisplayName("extractToken выбрасывает AdminAuthenticationException, если передан null")
    @Test
    void extractTokenWithNullHeder() {
        AdminAuthenticationException e = assertThrows(AdminAuthenticationException.class, () -> {
            AdminAuthHeader.extractToken(null);
        });
        assertEquals("Missing or malformed Authorization header", e.getMessage());
    }

    @DisplayName("extractToken выбрасывает AdminAuthenticationException, если передан некорректный заголовок")
    @Test
    void extractTokenDoesNotStartWithBearer() {
        AdminAuthenticationException e = assertThrows(AdminAuthenticationException.class, () -> {
            AdminAuthHeader.extractToken("someText");
        });
        assertEquals("Missing or malformed Authorization header", e.getMessage());
    }

    @DisplayName("extractToken правильно обрабатывает заголовок с токеном")
    @Test
    void extractToken(){
        String teken = AdminAuthHeader.extractToken("Bearer someToken");
        assertEquals("someToken", teken);
    }
}