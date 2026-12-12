package best_quizbot.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class AdminSessionTest {

    private final String validToken = "token-123";
    private final long validUserId = 42L;
    private final LocalDateTime validExpiresAt = LocalDateTime.now().plusMinutes(30);


    @DisplayName("Конструктор выбрасывает исключение, если token == null или \"\"")
    @ParameterizedTest
    @NullAndEmptySource
    void throwsWhenTokenIsNullOrEmpty(String invalidToken) {
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class,
                () -> new AdminSession(invalidToken, validUserId, validExpiresAt));
        assertEquals("Token must not be blank", thrown.getMessage());
    }


    @DisplayName("Конструктор выбрасывает исключение, если token состоит только из пробелов")
    @ParameterizedTest
    @ValueSource(strings = {" ", "   ", "\n\t"})
    void throwsWhenTokenIsBlank(String blankToken) {
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class,
                () -> new AdminSession(blankToken, validUserId, validExpiresAt));
        assertEquals("Token must not be blank", thrown.getMessage());
    }

    @DisplayName("Конструктор выбрасывает исключение, если userId не положительный")
    @ParameterizedTest
    @ValueSource(longs = {0L, -1L, Long.MIN_VALUE})
    void throwsWhenUserIdIsNotPositive(long invalidUserId) {
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class,
                () -> new AdminSession(validToken, invalidUserId, validExpiresAt));
        assertEquals("UserId must be a positive number", thrown.getMessage());
    }


    @DisplayName("Конструктор выбрасывает исключение, если expiresAt == null")
    @Test
    void throwsWhenExpiresAtIsNull() {
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class,
                () -> new AdminSession(validToken, validUserId, null));
        assertEquals("ExpiresAt must not be null", thrown.getMessage());
    }


    @DisplayName("Конструктор не бросает исключение и сохраняет поля для типичных валидных данных")
    @Test
    void doesNotThrowAndStoresFieldsForTypicalArgs() {
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(1);
        AdminSession session = assertDoesNotThrow(() -> new AdminSession("token-a", 1L, expiresAt));

        assertEquals("token-a", session.token);
        assertEquals(1L, session.userId);
        assertEquals(expiresAt, session.expiresAt);
    }

    @DisplayName("Конструктор не бросает исключение при userId == Long.MAX_VALUE")
    @Test
    void doesNotThrowForMaxLongUserId() {
        AdminSession session = assertDoesNotThrow(
                () -> new AdminSession(validToken, Long.MAX_VALUE, validExpiresAt));

        assertEquals(Long.MAX_VALUE, session.userId);
    }

    @DisplayName("Конструктор не бросает исключение, если expiresAt уже в прошлом — " +
            "сам факт истечения проверяется отдельно через isExpired, не в конструкторе")
    @Test
    void doesNotThrowWhenExpiresAtIsInThePast() {
        LocalDateTime pastExpiresAt = LocalDateTime.now().minusMinutes(5);
        AdminSession session = assertDoesNotThrow(
                () -> new AdminSession(validToken, validUserId, pastExpiresAt));

        assertEquals(pastExpiresAt, session.expiresAt);
    }

    @DisplayName("isExpired возвращает false, если now раньше expiresAt")
    @Test
    void isExpiredReturnsFalseWhenNowBeforeExpiresAt() {
        LocalDateTime expiresAt = LocalDateTime.of(2026, 1, 1, 12, 0);
        AdminSession session = new AdminSession(validToken, validUserId, expiresAt);

        assertFalse(session.isExpired(expiresAt.minusSeconds(1)));
    }

    @DisplayName("isExpired возвращает true, если now равен expiresAt (граница — сессия уже считается истёкшей)")
    @Test
    void isExpiredReturnsTrueWhenNowEqualsExpiresAt() {
        LocalDateTime expiresAt = LocalDateTime.of(2026, 1, 1, 12, 0);
        AdminSession session = new AdminSession(validToken, validUserId, expiresAt);

        assertTrue(session.isExpired(expiresAt));
    }

    @DisplayName("isExpired возвращает true, если now позже expiresAt")
    @Test
    void isExpiredReturnsTrueWhenNowAfterExpiresAt() {
        LocalDateTime expiresAt = LocalDateTime.of(2026, 1, 1, 12, 0);
        AdminSession session = new AdminSession(validToken, validUserId, expiresAt);

        assertTrue(session.isExpired(expiresAt.plusSeconds(1)));
    }
}
