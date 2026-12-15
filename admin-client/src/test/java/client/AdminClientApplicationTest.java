
package client;

import client.dialog.AdminDialogHandler;
import client.dialog.AdminDialogResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Admin Client's job is to:
 * 1) welcome the user;
 * 2) pass user's messages to DialogHandler
 * 3) print out DialogHandler's responses
 * 4) to exit when requested
 */

class AdminClientApplicationTest {

    private AdminDialogHandler adminDialogHandler;
    private ByteArrayOutputStream outputStream;
    private PrintStream printStream;

    @BeforeEach
    void setUp() {
        adminDialogHandler = mock(AdminDialogHandler.class);
        outputStream = new ByteArrayOutputStream();
        printStream = new PrintStream(
                outputStream, true, StandardCharsets.UTF_8
        );
    }

    private String getOutput() {
        return outputStream.toString(StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("Admin application displays welcome message and menu")
    void testWelcomeMessageAndMenu() {

        String input = "12345\nq\n";

        when(adminDialogHandler.handleMessage("q"))
                .thenReturn(new AdminDialogResponse("Goodbye!", true));

        AdminClientApplication.run(
                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                printStream,
                telegramId -> adminDialogHandler
        );

        String output = getOutput();

        assertTrue(output.contains(
                "Welcome to the Quiz-bot Admin Console!"
        ));
        assertTrue(output.contains("Enter your Telegram ID:"));
        assertTrue(output.contains("Enter 'login' to authenticate."));
        assertTrue(output.contains(
                "Enter 'set-password' to set your initial password."
        ));
        assertTrue(output.contains(
                "Enter 'h' to see all available commands."
        ));
        assertTrue(output.contains("Enter 'q' to quit."));
    }

    @ParameterizedTest
    @ValueSource(longs = {
            -1234L, //AdminClientApplication should not check for whether the telegramId
            // is within a valid range, that's the AdminRestController's contract
            0,
            987654321L
    })
    @DisplayName("Admin application passes Telegram ID to AdminDialogHandler")
    void testTelegramIdIsPassedToAdminDialogHandler(long expectedTelegramId) {

        String input = expectedTelegramId + "\nq\n";

        AtomicLong receivedTelegramId = new AtomicLong(-1);

        when(adminDialogHandler.handleMessage("q"))
                .thenReturn(new AdminDialogResponse("Goodbye!", true));

        AdminClientApplication.run(
                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                printStream,
                telegramId -> {
                    receivedTelegramId.set(telegramId);
                    return adminDialogHandler;
                }
        );

        assertEquals(expectedTelegramId, receivedTelegramId.get());
    }

    @Test
    @DisplayName("Admin application trims whitespace from Telegram ID")
    void testTelegramIdIsTrimmed() {

        String input = "  12345  \nq\n";

        AtomicLong receivedTelegramId = new AtomicLong(-1);

        when(adminDialogHandler.handleMessage("q"))
                .thenReturn(new AdminDialogResponse("Goodbye!", true));

        AdminClientApplication.run(
                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                printStream,
                telegramId -> {
                    receivedTelegramId.set(telegramId);
                    return adminDialogHandler;
                }
        );

        assertEquals(12345L, receivedTelegramId.get());
    }

    @Test
    @DisplayName("Admin application forwards user messages to AdminDialogHandler")
    void testUserMessagesAreForwarded() {

        String input = "12345\nlogin\nset-password\nh\nq\n";

        when(adminDialogHandler.handleMessage("login"))
                .thenReturn(new AdminDialogResponse("Login response", false));

        when(adminDialogHandler.handleMessage("set-password"))
                .thenReturn(new AdminDialogResponse("Password response", false));

        when(adminDialogHandler.handleMessage("h"))
                .thenReturn(new AdminDialogResponse("Help message", false));

        when(adminDialogHandler.handleMessage("q"))
                .thenReturn(new AdminDialogResponse("Goodbye!", true));

        AdminClientApplication.run(
                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                printStream,
                telegramId -> adminDialogHandler
        );

        verify(adminDialogHandler).handleMessage("login");
        verify(adminDialogHandler).handleMessage("set-password");
        verify(adminDialogHandler).handleMessage("h");
        verify(adminDialogHandler).handleMessage("q");

        verifyNoMoreInteractions(adminDialogHandler);
    }

    @Test
    @DisplayName("Admin application prints responses from AdminDialogHandler")
    void testDialogResponsesArePrinted() {

        String input = "12345\nlogin\nset-password\nq\n";

        when(adminDialogHandler.handleMessage("login"))
                .thenReturn(new AdminDialogResponse("Login successful", false));

        when(adminDialogHandler.handleMessage("set-password"))
                .thenReturn(new AdminDialogResponse("Password set", false));

        when(adminDialogHandler.handleMessage("q"))
                .thenReturn(new AdminDialogResponse("Goodbye!", true));

        AdminClientApplication.run(
                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                printStream,
                telegramId -> adminDialogHandler
        );

        String output = getOutput();

        assertTrue(output.contains("Login successful"));
        assertTrue(output.contains("Password set"));
        assertTrue(output.contains("Goodbye!"));
    }

    @Test
    @DisplayName("Admin application continues until exit is requested")
    void testApplicationContinuesUntilExitRequested() {

        String input = "12345\nlogin\nh\nq\n";

        when(adminDialogHandler.handleMessage("login"))
                .thenReturn(new AdminDialogResponse("Login response", false));

        when(adminDialogHandler.handleMessage("h"))
                .thenReturn(new AdminDialogResponse("Help", false));

        when(adminDialogHandler.handleMessage("q"))
                .thenReturn(new AdminDialogResponse("Goodbye!", true));

        AdminClientApplication.run(
                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                printStream,
                telegramId -> adminDialogHandler
        );

        verify(adminDialogHandler, times(1)).handleMessage("login");
        verify(adminDialogHandler, times(1)).handleMessage("h");
        verify(adminDialogHandler, times(1)).handleMessage("q");
    }

    @Test
    @DisplayName("Admin application stops processing messages after exit is requested")
    void testApplicationStopsAfterExitRequested() {

        String input = "12345\nq\nlogin\nh\n";

        when(adminDialogHandler.handleMessage("q"))
                .thenReturn(new AdminDialogResponse("Goodbye!", true));

        AdminClientApplication.run(
                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                printStream,
                telegramId -> adminDialogHandler
        );

        verify(adminDialogHandler, times(1)).handleMessage("q");

        verifyNoMoreInteractions(adminDialogHandler);
    }

    @Test
    @DisplayName("Admin application creates AdminDialogHandler only once")
    void testAdminDialogHandlerIsCreatedOnlyOnce() {

        String input = "12345\nlogin\nh\nq\n";

        AtomicLong factoryCalls = new AtomicLong(0);

        when(adminDialogHandler.handleMessage("login"))
                .thenReturn(new AdminDialogResponse("Login response", false));

        when(adminDialogHandler.handleMessage("h"))
                .thenReturn(new AdminDialogResponse("Help", false));

        when(adminDialogHandler.handleMessage("q"))
                .thenReturn(new AdminDialogResponse("Goodbye!", true));

        AdminClientApplication.run(
                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                printStream,
                telegramId -> {
                    factoryCalls.incrementAndGet();
                    return adminDialogHandler;
                }
        );

        assertEquals(1, factoryCalls.get());
    }

    @Test
    @DisplayName("Admin application asks again when Telegram ID is invalid")
    void testInvalidTelegramId() {

        String input = "invalid_id\n12345\nq\n";

        when(adminDialogHandler.handleMessage("q"))
                .thenReturn(new AdminDialogResponse("Goodbye!", true));

        AdminClientApplication.run(
                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                printStream,
                telegramId -> adminDialogHandler
        );

        String output = getOutput();

        assertTrue(output.contains(
                "Invalid Telegram ID. Please enter an integer number in a single line with no spaces."
        ));

        verify(adminDialogHandler).handleMessage("q");
    }
}
