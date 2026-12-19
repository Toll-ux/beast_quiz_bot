package client.dialog;

import client.api.AdminBackendClient;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import client.api.dto.response.UserResponse;
import client.api.dto.response.QuestionResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminDialogHandlerTest {

    private static final long TELEGRAM_ID = 12345L;

    private AdminBackendClient adminBackendClient;
    private AdminDialogHandler adminDialogHandler;

    @BeforeEach
    void setUp() {
        adminBackendClient = mock(AdminBackendClient.class);
        adminDialogHandler =
                new AdminDialogHandler(adminBackendClient, TELEGRAM_ID);
    }

    // -------------------- MAIN MENU --------------------

    @DisplayName("Ответ на null сообщение")
    @Test
    void handleMessage_nullMessage_returnsRequestToEnterCommand() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage(null);

        assertEquals("Please enter a command.", response.message());
        assertFalse(response.exitRequested());

        verifyNoInteractions(adminBackendClient);
    }

    @DisplayName("Ответ на пустое сообщение")
    @Test
    void handleMessage_blankMessage_returnsRequestToEnterCommand() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage("   ");

        assertEquals("Please enter a command.", response.message());
        assertFalse(response.exitRequested());

        verifyNoInteractions(adminBackendClient);
    }

    @DisplayName("Ответ на неизвестную команду")
    @Test
    void handleMessage_unknownCommand_returnsErrorMessage() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage("unknown");

        assertEquals(
                "Unknown command. Enter 'h' to see available commands.",
                response.message()
        );

        assertFalse(response.exitRequested());

        verifyNoInteractions(adminBackendClient);
    }

    @DisplayName("Правильная работа команды q")
    @Test
    void handleMessage_quitCommand_returnsGoodbyeAndRequestsExit() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage("q");

        assertEquals("Goodbye!", response.message());
        assertTrue(response.exitRequested());

        verifyNoInteractions(adminBackendClient);
    }

    @DisplayName("Правильная работа команды quit")
    @Test
    void handleMessage_quitAlias_returnsGoodbyeAndRequestsExit() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage("quit");

        assertEquals("Goodbye!", response.message());
        assertTrue(response.exitRequested());

        verifyNoInteractions(adminBackendClient);
    }

    @DisplayName("Правильная работа команды h")
    @Test
    void handleMessage_helpCommand_returnsHelpInformation() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage("h");

        assertTrue(response.message().contains("Authentication:"));
        assertTrue(response.message().contains("Users:"));
        assertTrue(response.message().contains("Questions:"));
        assertTrue(response.message().contains("create-question"));
        assertTrue(response.message().contains("Correct answer indexes start at 0."));

        assertFalse(response.exitRequested());

        verifyNoInteractions(adminBackendClient);
    }

    @DisplayName("Правильная обработка команды с лишними пробелами и верхним регистром")
    @Test
    void handleMessage_commandIsCaseInsensitiveAndTrimmed() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage("  H  ");

        assertTrue(response.message().contains("Authentication:"));
        assertFalse(response.exitRequested());

        verifyNoInteractions(adminBackendClient);
    }

    // -------------------- AUTHENTICATION --------------------

    @DisplayName("Переход в состояние ожидания пароля при вводе login")
    @Test
    void handleMessage_loginCommand_requestsPassword() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage("login");

        assertEquals("Enter your password:", response.message());
        assertFalse(response.exitRequested());

        verifyNoInteractions(adminBackendClient);
    }

    @DisplayName("Успешная авторизация")
    @Test
    void handleLogin_validPassword_returnsSuccessMessage() {
        adminDialogHandler.handleMessage("login");

        AdminDialogResponse response =
                adminDialogHandler.handleMessage("password123");

        assertEquals("Successfully logged in!", response.message());
        assertFalse(response.exitRequested());

        verify(adminBackendClient).login(TELEGRAM_ID, "password123");
    }

    @DisplayName("Обработка ошибки при авторизации")
    @Test
    void handleLogin_invalidPassword_returnsErrorMessage() {
        doThrow(new HttpClientErrorException(HttpStatus.BAD_REQUEST))
                .when(adminBackendClient)
                .login(TELEGRAM_ID, "wrong");

        adminDialogHandler.handleMessage("login");

        AdminDialogResponse response =
                adminDialogHandler.handleMessage("wrong");

        assertTrue(response.message().contains("HTTP 400"));
        assertFalse(response.exitRequested());

        verify(adminBackendClient).login(TELEGRAM_ID, "wrong");
    }

    @DisplayName("Переход в состояние ожидания нового пароля")
    @Test
    void handleMessage_setPasswordCommand_requestsNewPassword() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage("set-password");

        assertEquals("Enter your new password:", response.message());
        assertFalse(response.exitRequested());

        verifyNoInteractions(adminBackendClient);
    }

    @DisplayName("Успешная установка первоначального пароля")
    @Test
    void handleSetPassword_validPassword_returnsSuccessMessage() {
        adminDialogHandler.handleMessage("set-password");

        AdminDialogResponse response =
                adminDialogHandler.handleMessage("newPassword123");

        assertEquals(
                "Password successfully set. You can now log in.",
                response.message()
        );

        verify(adminBackendClient)
                .setPassword(TELEGRAM_ID, "newPassword123");
    }

    @DisplayName("Успешный выход из аккаунта")
    @Test
    void handleMessage_logoutCommand_returnsSuccessMessage() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage("logout");

        assertEquals("Successfully logged out.", response.message());
        assertFalse(response.exitRequested());

        verify(adminBackendClient).logout();
    }

    // -------------------- USERS --------------------

    @DisplayName("Получение списка пользователей")
    @Test
    void handleMessage_usersCommand_callsReadAllUsers() {
        when(adminBackendClient.readAllUsers())
                .thenReturn(List.of());

        AdminDialogResponse response =
                adminDialogHandler.handleMessage("users");

        assertEquals("There are no users.", response.message());
        assertFalse(response.exitRequested());

        verify(adminBackendClient).readAllUsers();
    }

    @DisplayName("Создание пользователя с правильными аргументами")
    @Test
    void handleCreateUser_validArguments_createsUser() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage(
                        "create-user|username|nickname|100"
                );

        assertEquals(
                "Fake user successfully created.",
                response.message()
        );

        assertFalse(response.exitRequested());

        verify(adminBackendClient).createFakeUser(
                "username",
                "nickname",
                100
        );
    }

    @DisplayName("Правильное форматирование информации о пользователе")
    @Test
    void handleMessage_userCommand_returnsFormattedUserInformation() {
        UserResponse user = mock(UserResponse.class);

        when(user.userId()).thenReturn(12345L);
        when(user.username()).thenReturn("alice");
        when(user.nickname()).thenReturn("Alice");
        when(user.totalScore()).thenReturn(150);
        when(user.isAdmin()).thenReturn(true);
        when(user.isUserReal()).thenReturn(false);
        when(user.archivedAt()).thenReturn(null);

        when(adminBackendClient.readUser(12345L)).thenReturn(user);

        AdminDialogResponse response =
                adminDialogHandler.handleMessage("user|12345");

        assertEquals("""
            User ID: 12345
            Username: alice
            Nickname: Alice
            Total score: 150
            Admin: true
            Real user: false
            Status: Active
            --------------------------
            """, response.message());

        assertFalse(response.exitRequested());

        verify(adminBackendClient).readUser(12345L);
    }

    @DisplayName("Создание пользователя с нечисловым score")
    @Test
    void handleCreateUser_nonNumericScore_returnsError() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage(
                        "create-user|username|nickname|abc"
                );

        assertTrue(response.message().startsWith(
                "Invalid command arguments:"
        ));

        verify(adminBackendClient, never())
                .createFakeUser(anyString(), anyString(), anyInt());
    }

    @DisplayName("Создание пользователя с недостаточным количеством аргументов")
    @Test
    void handleCreateUser_missingArguments_returnsError() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage(
                        "create-user|username|nickname"
                );

        assertTrue(response.message().contains("Expected 3 arguments"));

        verify(adminBackendClient, never())
                .createFakeUser(anyString(), anyString(), anyInt());
    }

    @DisplayName("Обновление пользователя с правильными аргументами")
    @Test
    void handleUpdateUser_validArguments_updatesUser() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage(
                        "update-user|10|username|nickname|100|true"
                );

        assertEquals("User successfully updated.", response.message());

        verify(adminBackendClient).updateUser(
                10L,
                "username",
                "nickname",
                100,
                true
        );
    }

    @DisplayName("Архивация пользователя")
    @Test
    void handleArchiveUser_validId_archivesUser() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage("archive-user|10");

        assertEquals("User successfully archived.", response.message());

        verify(adminBackendClient).archiveUser(10L);
    }

    @DisplayName("Архивация пользователя с неправильным количеством аргументов")
    @Test
    void handleArchiveUser_wrongArgumentCount_returnsError() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage("archive-user|10|extra");

        assertTrue(response.message().startsWith(
                "Invalid command arguments:"
        ));

        verify(adminBackendClient, never()).archiveUser(anyLong());
    }

    @DisplayName("Восстановление пользователя")
    @Test
    void handleRestoreUser_validId_restoresUser() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage("restore-user|10");

        assertEquals("User successfully restored.", response.message());

        verify(adminBackendClient).restoreUser(10L);
    }

    @DisplayName("Восстановление пользователя с нечисловым ID")
    @Test
    void handleRestoreUser_nonNumericId_returnsError() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage("restore-user|abc");

        assertTrue(response.message().startsWith(
                "Invalid command arguments:"
        ));

        verify(adminBackendClient, never()).restoreUser(anyLong());
    }

    @DisplayName("Пользователь форматируется с временем архивации, если архивирован")
    @Test
    void handleMessage_userCommand_returnsArchivedStatusForArchivedUser() {
        UserResponse user = mock(UserResponse.class);

        when(user.userId()).thenReturn(12345L);
        when(user.username()).thenReturn("alice");
        when(user.nickname()).thenReturn("Alice");
        when(user.totalScore()).thenReturn(150);
        when(user.isAdmin()).thenReturn(false);
        when(user.isUserReal()).thenReturn(true);
        when(user.archivedAt()).thenReturn("2026-12-16T13:09:30.492795");

        when(adminBackendClient.readUser(12345L)).thenReturn(user);

        AdminDialogResponse response =
                adminDialogHandler.handleMessage("user|12345");

        assertTrue(response.message().contains(
                "Status: Archived at 2026-12-16T13:09:30.492795"
        ));
    }

    @DisplayName("Получение пользователя с нечисловым ID")
    @Test
    void handleReadUser_nonNumericId_returnsError() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage("user|abc");

        assertTrue(response.message().startsWith(
                "Invalid command arguments:"
        ));

        verify(adminBackendClient, never()).readUser(anyLong());
    }

    // -------------------- QUESTIONS --------------------

    @DisplayName("Правильное получение и форматирование вопроса")
    @Test
    void handleMessage_questionCommand_returnsFormattedQuestion() {
        QuestionResponse question = mock(QuestionResponse.class);

        when(question.id()).thenReturn(42);
        when(question.text()).thenReturn("What is Java?");
        when(question.answers()).thenReturn(
                List.of("Programming language", "Coffee", "Operating system")
        );
        when(question.correctAnswerIndexes()).thenReturn(Set.of(0, 1));

        when(adminBackendClient.readQuestion(42L)).thenReturn(question);

        AdminDialogResponse response =
                adminDialogHandler.handleMessage("question|42");

        assertTrue(response.message().contains("ID: 42"));
        assertTrue(response.message().contains("Question: What is Java?"));
        assertTrue(response.message().contains(
                "0: Programming language\n" +
                        "1: Coffee\n" +
                        "2: Operating system\n"
        ));
        assertTrue(response.message().contains(
                "Correct answer indexes: "
        ));
        assertTrue(response.message().endsWith(
                "\n--------------------------"
        ));

        int indexesStart = response.message().indexOf("Correct answer indexes: ")
                + "Correct answer indexes: ".length();
        String indexes = response.message()
                .substring(indexesStart, response.message().indexOf("\n", indexesStart));

        Set<Integer> actualIndexes = Arrays.stream(
                        indexes.replace("[", "").replace("]", "").split(",")
                )
                .map(String::trim)
                .map(Integer::parseInt)
                .collect(Collectors.toSet());

        assertEquals(Set.of(0, 1), actualIndexes);
        assertFalse(response.exitRequested());

        verify(adminBackendClient).readQuestion(42L);
    }

    @DisplayName("Получение списка вопросов")
    @Test
    void handleMessage_questionsCommand_callsReadAllQuestions() {
        when(adminBackendClient.readAllQuestions())
                .thenReturn(List.of());

        AdminDialogResponse response =
                adminDialogHandler.handleMessage("questions");

        assertEquals("There are no questions.", response.message());
        assertFalse(response.exitRequested());

        verify(adminBackendClient).readAllQuestions();
    }

    @DisplayName("Создание вопроса с правильными аргументами")
    @Test
    void handleCreateQuestion_validArguments_createsQuestion() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage(
                        "create-question|What is Java?|Programming language;Coffee;Operating system|0"
                );

        assertEquals(
                "Question successfully created.",
                response.message()
        );

        assertFalse(response.exitRequested());

        verify(adminBackendClient).createQuestion(
                "What is Java?",
                List.of(
                        "Programming language",
                        "Coffee",
                        "Operating system"
                ),
                Set.of(0)
        );
    }

    @DisplayName("Создание вопроса с несколькими правильными ответами")
    @Test
    void handleCreateQuestion_multipleCorrectIndexes_createsQuestion() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage(
                        "create-question|Select programming languages|Java;Python;Coffee|0;1"
                );

        assertEquals(
                "Question successfully created.",
                response.message()
        );

        verify(adminBackendClient).createQuestion(
                "Select programming languages",
                List.of("Java", "Python", "Coffee"),
                Set.of(0, 1)
        );
    }

    @DisplayName("Создание вопроса с нечисловым индексом правильного ответа")
    @Test
    void handleCreateQuestion_nonNumericCorrectIndex_returnsError() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage(
                        "create-question|What is Java?|Java;Coffee;Python|abc"
                );

        assertTrue(response.message().startsWith(
                "Invalid command arguments:"
        ));

        assertFalse(response.exitRequested());

        verify(adminBackendClient, never())
                .createQuestion(anyString(), anyList(), anySet());
    }

    @DisplayName("Создание вопроса с несколькими индексами, один из которых не является числом")
    @Test
    void handleCreateQuestion_oneNonNumericIndex_returnsError() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage(
                        "create-question|Question?|A;B;C|0;abc"
                );

        assertTrue(response.message().startsWith(
                "Invalid command arguments:"
        ));

        verify(adminBackendClient, never())
                .createQuestion(anyString(), anyList(), anySet());
    }

    @DisplayName("Создание вопроса с индексом правильного ответа вне допустимого диапазона")
    @Test
    void handleCreateQuestion_correctIndexOutOfBounds_returnsError() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage(
                        "create-question|What is Java?|Java;Coffee;Python;Not java, obviously|4"
                );

        assertNotEquals(
                "Question successfully created.", response.message()
        );

        assertFalse(response.exitRequested());

        verify(adminBackendClient, never())
                .createQuestion(anyString(), anyList(), anySet());
    }

    @DisplayName("Создание вопроса с отрицательным индексом правильного ответа")
    @Test
    void handleCreateQuestion_negativeCorrectIndex_returnsError() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage(
                        "create-question|What is Java?|Java;Coffee;Python|-1"
                );

        assertNotEquals(
                "Question successfully created.", response.message()
        );

        verify(adminBackendClient, never())
                .createQuestion(anyString(), anyList(), anySet());
    }

    @DisplayName("Создание вопроса с недостаточным количеством аргументов")
    @Test
    void handleCreateQuestion_missingArguments_returnsError() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage(
                        "create-question|What is Java?|Java;Coffee"
                );

        assertTrue(response.message().contains("Expected 3 arguments"));

        verify(adminBackendClient, never())
                .createQuestion(anyString(), anyList(), anySet());
    }

    @DisplayName("Обновление вопроса с правильными аргументами")
    @Test
    void handleUpdateQuestion_validArguments_updatesQuestion() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage(
                        "update-question|10|What is Java?|Java;Coffee;Python|0;2"
                );

        assertEquals(
                "Question successfully updated.",
                response.message()
        );

        verify(adminBackendClient).updateQuestion(
                10L,
                "What is Java?",
                List.of("Java", "Coffee", "Python"),
                Set.of(0, 2)
        );
    }

    @DisplayName("Архивация вопроса")
    @Test
    void handleArchiveQuestion_validId_archivesQuestion() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage("archive-question|10");

        assertEquals(
                "Question successfully archived.",
                response.message()
        );

        verify(adminBackendClient).archiveQuestion(10L);
    }

    @DisplayName("Восстановление вопроса из архива")
    @Test
    void handleRestoreQuestion_validId_restoresQuestion() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage("restore-question|10");

        assertEquals(
                "Question successfully restored.",
                response.message()
        );

        verify(adminBackendClient).restoreQuestion(10L);
    }

    // -------------------- REST CLIENT ERRORS --------------------

    @DisplayName("Обработка ошибки 400 от RestClient")
    @Test
    void handleMessage_backendReturnsBadRequest_returnsErrorMessage() {
        when(adminBackendClient.readAllUsers())
                .thenThrow(new HttpClientErrorException(HttpStatus.BAD_REQUEST));

        AdminDialogResponse response =
                adminDialogHandler.handleMessage("users");

        assertEquals("HTTP 400: BAD_REQUEST", response.message());
        assertFalse(response.exitRequested());

        verify(adminBackendClient).readAllUsers();
    }

    @DisplayName("Обработка ошибки RestClient с сообщением от backend")
    @Test
    void handleMessage_backendReturnsErrorMessage_extractsMessage() {
        HttpClientErrorException exception =
                HttpClientErrorException.create(
                        HttpStatus.BAD_REQUEST,
                        "Bad Request",
                        HttpHeaders.EMPTY,
                        "{\"message\":\"Invalid user ID\"}"
                                .getBytes(StandardCharsets.UTF_8),
                        StandardCharsets.UTF_8
                );

        when(adminBackendClient.readAllUsers())
                .thenThrow(exception);

        AdminDialogResponse response =
                adminDialogHandler.handleMessage("users");

        assertEquals("Invalid user ID", response.message());

        verify(adminBackendClient).readAllUsers();
    }

    @DisplayName("Ошибка при вводе некорректного ID вопроса")
    @Test
    void handleMessage_questionCommandWithInvalidId_returnsError() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage("question|abc");

        assertEquals(
                "Invalid command arguments: For input string: \"abc\"",
                response.message()
        );

        assertFalse(response.exitRequested());

        verifyNoInteractions(adminBackendClient);
    }

    @DisplayName("Ошибка при отсутствии ID вопроса")
    @Test
    void handleMessage_questionCommandWithoutId_returnsError() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage("question");

        assertEquals(
                "Invalid command arguments: Expected 1 arguments, but received 0.",
                response.message()
        );

        assertFalse(response.exitRequested());

        verifyNoInteractions(adminBackendClient);
    }

    @DisplayName("Очистка авторизации при ошибке Unauthorized")
    @Test
    void handleMessage_unauthorized_clearsAuthentication() {
        HttpClientErrorException exception =
                HttpClientErrorException.create(
                        HttpStatus.UNAUTHORIZED,
                        "Unauthorized",
                        HttpHeaders.EMPTY,
                        new byte[0],
                        StandardCharsets.UTF_8
                );

        when(adminBackendClient.readAllUsers())
                .thenThrow(exception);

        AdminDialogResponse response =
                adminDialogHandler.handleMessage("users");

        assertEquals(
                "Your session has expired or is invalid. Please log in again.",
                response.message()
        );

        assertFalse(response.exitRequested());

        verify(adminBackendClient).clearAuthentication();
    }

    @DisplayName("Обработка отсутствующей авторизации")
    @Test
    void handleMessage_notAuthenticated_returnsErrorMessage() {
        when(adminBackendClient.readAllUsers())
                .thenThrow(new IllegalStateException());

        AdminDialogResponse response =
                adminDialogHandler.handleMessage("users");

        assertEquals(
                "You are not authenticated. Please log in again.",
                response.message()
        );

        assertFalse(response.exitRequested());
    }

    @DisplayName("formatQuestion_activeQuestion отображает статус активный")
    @Test
    void formatQuestion_activeQuestion_showsStatusActive() {
        QuestionResponse active = questionResponseWithArchivedAt(null);
        when(adminBackendClient.readQuestion(42L)).thenReturn(active);

        AdminDialogResponse response =
                adminDialogHandler.handleMessage("question|42");

        assertTrue(response.message().contains("Status: Active"));
        assertFalse(response.message().contains("null"));
    }

    @DisplayName("formatQuestion_archivedQuestion отображает дату архивации")
    @Test
    void formatQuestion_archivedQuestion_showsArchivedAtTime() {
        QuestionResponse archived =
                questionResponseWithArchivedAt("2026-12-16T13:09:30.492795");
        when(adminBackendClient.readQuestion(42L)).thenReturn(archived);

        AdminDialogResponse response =
                adminDialogHandler.handleMessage("question|42");

        assertTrue(response.message().contains(
                "Status: Archived at 2026-12-16T13:09:30.492795"
        ));
        assertFalse(response.message().contains("Status: Active"));
    }

    @DisplayName("handleArchiveQuestion_wrongArgumentCount возвращает ошибку")
    @Test
    void handleArchiveQuestion_wrongArgumentCount_returnsError() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage("archive-question|10|extra");

        assertEquals(
                "Invalid command arguments: Expected 1 arguments, but received 2.",
                response.message()
        );
        assertFalse(response.exitRequested());

        verify(adminBackendClient, never()).archiveQuestion(anyLong());
    }

    @DisplayName("handleRestoreQuestion_nonNumericId возвращает ошибку")
    @Test
    void handleRestoreQuestion_nonNumericId_returnsError() {
        AdminDialogResponse response =
                adminDialogHandler.handleMessage("restore-question|abc");

        assertTrue(response.message().startsWith("Invalid command arguments:"));
        assertFalse(response.exitRequested());

        verify(adminBackendClient, never()).restoreQuestion(anyLong());
    }

    @DisplayName("helpContainsArchiveAndRestoreCommands содержит команды архивации и восстановления")
    @Test
    void helpContainsArchiveAndRestoreCommands() {
        AdminDialogResponse response = adminDialogHandler.handleMessage("h");

        assertTrue(response.message().contains("archive-question|id"));
        assertTrue(response.message().contains("restore-question|id"));
        assertFalse(response.message().contains("delete-question"));

        assertTrue(response.message().contains("archive-user|userId"));
        assertTrue(response.message().contains("restore-user|userId"));
        assertFalse(response.message().contains("delete-user"));
    }

    /**
     * @param archivedAt значение поля archivedAt в ответе backend; null - вопрос активен
     * @return замоканный QuestionResponse с фиксированными текстом и ответами
     */
    private QuestionResponse questionResponseWithArchivedAt(String archivedAt) {
        QuestionResponse question = mock(QuestionResponse.class);

        when(question.id()).thenReturn(42);
        when(question.text()).thenReturn("What is Java?");
        when(question.answers()).thenReturn(List.of("Java", "Coffee"));
        when(question.correctAnswerIndexes()).thenReturn(Set.of(0));
        when(question.archivedAt()).thenReturn(archivedAt);

        return question;
    }

}
