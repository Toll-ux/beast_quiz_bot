package best_quizbot.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class AdminCredentialsTest {

    private final long userId = 100L;
    private final String passwordHash = "password";

    private static Stream<Arguments> invalidUserId(){
        return Stream.of(
                Arguments.of("userId = 0", 0L, "password"),
                Arguments.of("userId = -100", -100L, "password"),
                Arguments.of("userId = Long.MIN_VALUE", Long.MIN_VALUE, "password")
        );
    }

    @DisplayName("Конструктор выбрасывает исключение, если userId не положительный")
    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidUserId")
    void constructorUserIdInvalid(String label, long userId, String passwordHash){
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class,
                () -> new AdminCredentials(userId, passwordHash));
        assertEquals("User id must be a positive number.", thrown.getMessage());
    }

    @DisplayName("Конструктор не бросает исключение, если passwordHash == null (пароль ещё не задан)")
    @Test
    void constructorPasswordHashNull(){
        assertDoesNotThrow(() -> new AdminCredentials(userId, null));
    }

    private static Stream<Arguments> invalidPasswordHash(){
        return Stream.of(
                Arguments.of("passwordHash = '\\n'", 1L, "\n"),
                Arguments.of("passwordHash = '\\t\\t\\n'", 100L, "\t\t\n"),
                Arguments.of("passwordHash = ''", Long.MAX_VALUE, "")
        );
    }

    @DisplayName("Конструктор выбрасывает исключение, если passwordHash пустой или состоит только из пробелов")
    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidPasswordHash")
    void constructorInvalidHash(String label, long userId, String passwordHash){
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class,
                () -> new AdminCredentials(userId, passwordHash));
        assertEquals("Password hash must not be blank (use null for \"not set yet\").",
                thrown.getMessage());
    }

    private static Stream<Arguments> validConstructorArgs(){
        return Stream.of(
                Arguments.of("обычный хеш", 1L, "password"),
                Arguments.of("userId = Long.MAX_VALUE", Long.MAX_VALUE, "password"),
                Arguments.of("непустая строка с пробелами по краям", 5L, "  secret  ")
        );
    }

    @DisplayName("Конструктор успешно создаёт объект для валидных userId и passwordHash")
    @ParameterizedTest(name = "{0}")
    @MethodSource("validConstructorArgs")
    void constructorValidArgsDoesNotThrow(String label, long userId, String passwordHash){
        AdminCredentials credentials = assertDoesNotThrow(() -> new AdminCredentials(userId, passwordHash));
        assertEquals(userId, credentials.getUserId());
        assertEquals(passwordHash, credentials.getPasswordHash());
    }

    @DisplayName("getUserId возвращает userId, переданный в конструктор")
    @Test
    void getUserId() {
        AdminCredentials adminCredentials = new AdminCredentials(userId, passwordHash);
        assertEquals(userId, adminCredentials.getUserId());
    }

    @DisplayName("getPasswordHash возвращает passwordHash, переданный в конструктор")
    @Test
    void getPasswordHash() {
        AdminCredentials adminCredentials = new AdminCredentials(userId, passwordHash);
        assertEquals(passwordHash, adminCredentials.getPasswordHash());
    }
}
