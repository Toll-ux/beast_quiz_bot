package best_quizbot.application.admin;
import best_quizbot.application.port.AdminCredentialsRepository;
import best_quizbot.application.port.AdminSessionRepository;
import best_quizbot.domain.AdminCredentials;
import best_quizbot.domain.AdminSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.*;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;


class AdminAuthServiceTest {
    private AdminAuthService adminAuthService;
    private final String token = "validToken";
    private final String password = "password";
    private final String passwordHash = "hashed-password";
    private final long telegramId = 123;
    private final long userId = 456L;
    private final AdminSessionRepository adminSessionRepo = mock(AdminSessionRepository.class);
    private final AdminCredentialsRepository adminCredentialsRepo = mock(AdminCredentialsRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);

    private final Duration SESSION_TTL = Duration.ofSeconds(2);

    @BeforeEach
    void setUp() {
        adminAuthService = new AdminAuthService(adminSessionRepo,
                adminCredentialsRepo,
                passwordEncoder,
                clock,
                SESSION_TTL
        );
    }

    // logout()
    @DisplayName("logout вызывает deleteSession с переданным токеном для любого значения")
    @ParameterizedTest
    @ValueSource(strings = {"", "\n", "AnyToken"})
    void logoutWithAnyToken(String currentToken) {
        assertDoesNotThrow(() -> adminAuthService.logout(currentToken));
        verify(adminSessionRepo).deleteSession(currentToken);
    }

    @DisplayName("logout вызывает deleteSession с конкретным токеном сессии")
    @Test
    void logoutExistingToken() {
        adminAuthService.logout(token);
        verify(adminSessionRepo).deleteSession(token);
    }

    // login()
    @DisplayName("login выбрасывает исключение, если telegramId не найден среди админов")
    @Test
    void loginWithInvalidTgId() {
        when(adminCredentialsRepo.findCredentialsByTelegramId(telegramId + 1))
                .thenReturn(Optional.empty());
        AdminAuthenticationException authException = assertThrows(AdminAuthenticationException.class,
                () -> adminAuthService.login(telegramId + 1, password));
        assertEquals("Cant find admin by telegramId", authException.getMessage());
    }

    @DisplayName("login выбрасывает исключение, если пароль у админа ещё не задан")
    @Test
    void loginWithoutSettingPassword() {
        when(adminCredentialsRepo.findCredentialsByTelegramId(telegramId))
                .thenReturn(Optional.of(new AdminCredentials(userId, null)));
        AdminAuthenticationException authException = assertThrows(AdminAuthenticationException.class,
                () -> adminAuthService.login(telegramId, password));
        assertEquals("Password is not set yet for this admin", authException.getMessage());
    }

    @DisplayName("login выбрасывает исключение, если пароль не совпал")
    @Test
    void loginWithInvalidPassword() {
        when(adminCredentialsRepo.findCredentialsByTelegramId(telegramId))
                .thenReturn(Optional.of(new AdminCredentials(userId, passwordHash)));
        when(passwordEncoder.matches("invalidPassword", passwordHash)).thenReturn(false);
        AdminAuthenticationException authException = assertThrows(AdminAuthenticationException.class,
                () -> adminAuthService.login(telegramId, "invalidPassword"));
        assertEquals("Password didnt match", authException.getMessage());
    }

    @DisplayName("login создаёт сессию с правильными token/userId/expiresAt и возвращает токен")
    @Test
    void loginNormal() {
        AdminCredentials credentials = new AdminCredentials(userId, passwordHash);
        when(adminCredentialsRepo.findCredentialsByTelegramId(telegramId))
                .thenReturn(Optional.of(credentials));
        when(passwordEncoder.matches(password, passwordHash)).thenReturn(true);
        String resultToken = adminAuthService.login(telegramId, password);
        assertNotNull(resultToken);
        LocalDateTime expectedExpiresAt = LocalDateTime.now(clock).plus(SESSION_TTL);
        verify(adminSessionRepo).createSession(argThat(session ->
                session.token.equals(resultToken)
                        && session.userId == userId
                        && session.expiresAt.equals(expectedExpiresAt)
        ));
    }

    // authenticate()
    @DisplayName("authenticate продлевает валидную сессию и возвращает userId")
    @Test
    void authenticateValidSession() {
        LocalDateTime notExpiredYet = LocalDateTime.now(clock).plusMinutes(10);
        AdminSession session = new AdminSession(token, userId, notExpiredYet);
        when(adminSessionRepo.findByToken(token)).thenReturn(Optional.of(session));
        long result = adminAuthService.authenticate(token);
        assertEquals(userId, result);
        LocalDateTime expectedNewExpiresAt = LocalDateTime.now(clock).plus(SESSION_TTL);
        verify(adminSessionRepo).extendSession(token, expectedNewExpiresAt);
    }

    @DisplayName("authenticate выбрасывает исключение и удаляет истёкшую сессию")
    @Test
    void authenticateExpiredSession() {
        LocalDateTime alreadyExpired = LocalDateTime.now(clock).minusMinutes(1);
        AdminSession session = new AdminSession(token, userId, alreadyExpired);
        when(adminSessionRepo.findByToken(token)).thenReturn(Optional.of(session));
        AdminAuthenticationException authException = assertThrows(AdminAuthenticationException.class,
                () -> adminAuthService.authenticate(token));
        assertEquals("Session expired", authException.getMessage());
        verify(adminSessionRepo).deleteSession(token);
    }

    @DisplayName("authenticate выбрасывает исключение, если токена нет в базе")
    @Test
    void authenticateTokenNotFound() {
        when(adminSessionRepo.findByToken(token)).thenReturn(Optional.empty());
        AdminAuthenticationException authException = assertThrows(AdminAuthenticationException.class,
                () -> adminAuthService.authenticate(token));
        assertEquals("Invalid session", authException.getMessage());
    }

    // setInitialPassword()
    @DisplayName("setInitialPassword выбрасывает исключение, если пароль пустой или из пробелов")
    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "\n"})
    void setInitialPasswordWithBlankPassword(String blankPassword) {
        AdminAuthenticationException authException = assertThrows(AdminAuthenticationException.class,
                () -> adminAuthService.setInitialPassword(telegramId, blankPassword));
        assertEquals("Can't handle such a stupidity", authException.getMessage());
    }

    @DisplayName("setInitialPassword выбрасывает исключение, если пароль == null")
    @Test
    void setInitialPasswordWithNullPassword() {
        AdminAuthenticationException authException = assertThrows(AdminAuthenticationException.class,
                () -> adminAuthService.setInitialPassword(telegramId, null));
        assertEquals("Can't handle such a stupidity", authException.getMessage());
    }

    @DisplayName("setInitialPassword выбрасывает исключение, если telegramId не найден среди админов")
    @Test
    void setInitialPasswordWithUnknownTelegramId() {
        when(adminCredentialsRepo.findCredentialsByTelegramId(telegramId))
                .thenReturn(Optional.empty());
        AdminAuthenticationException authException = assertThrows(AdminAuthenticationException.class,
                () -> adminAuthService.setInitialPassword(telegramId, "password"));
        assertEquals("Cant find admin by telegramId", authException.getMessage());
    }


    @DisplayName("setInitialPassword выбрасывает исключение, если пароль уже установлен")
    @Test
    void setInitialPasswordWithAlreadySetPassword() {
        when(adminCredentialsRepo.findCredentialsByTelegramId(telegramId))
                .thenReturn(Optional.of(new AdminCredentials(telegramId, "password")));
        AdminAuthenticationException authException = assertThrows(AdminAuthenticationException.class,
                () -> adminAuthService.setInitialPassword(telegramId, "password"));
        assertEquals("Password is already set for this admin", authException.getMessage());
    }

    @DisplayName("setInitialPassword успешно устанавливает пароль")
    @Test
    void setInitialPasswordSuccessfully() {
        when(adminCredentialsRepo.findCredentialsByTelegramId(telegramId))
                .thenReturn(Optional.of(new AdminCredentials(userId, null)));
        when(passwordEncoder.encode("password")).thenReturn(passwordHash);
        adminAuthService.setInitialPassword(telegramId, "password");
        verify(adminCredentialsRepo).savePasswordHash(telegramId, passwordHash);
    }

    @DisplayName("authenticate выбрасывает из сессии, когда с момента login прошло ровно TTL")
    @Test
    void authenticateAfterTtlElapsed_expiresSession() {
        AdminCredentials credentials = new AdminCredentials(userId, passwordHash);

        when(adminCredentialsRepo.findCredentialsByTelegramId(telegramId))
                .thenReturn(Optional.of(credentials));
        when(passwordEncoder.matches(password, passwordHash)).thenReturn(true);

        String issuedToken = adminAuthService.login(telegramId, password);
        ArgumentCaptor<AdminSession> sessionCaptor = ArgumentCaptor.forClass(AdminSession.class);
        verify(adminSessionRepo).createSession(sessionCaptor.capture());
        AdminSession issuedSession = sessionCaptor.getValue();

        assertEquals(LocalDateTime.now(clock).plus(SESSION_TTL), issuedSession.expiresAt);

        Clock shiftedClock = Clock.offset(clock, SESSION_TTL);
        AdminAuthService serviceAfterTtl = new  AdminAuthService(
                                                adminSessionRepo,
                                                adminCredentialsRepo,
                                                passwordEncoder,
                                                shiftedClock,
                                                SESSION_TTL);

        when(adminSessionRepo.findByToken(issuedToken)).thenReturn(Optional.of(issuedSession));

        Exception thrown = assertThrows(RuntimeException.class, () -> {
            serviceAfterTtl.authenticate(issuedToken);
        });

        assertEquals("Session expired", thrown.getMessage());
        verify(adminSessionRepo).deleteSession(issuedToken);
        verify(adminSessionRepo, never()).extendSession(eq(issuedToken), any());
    }

}