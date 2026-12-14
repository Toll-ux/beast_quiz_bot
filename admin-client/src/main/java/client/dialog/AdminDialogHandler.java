package client.dialog;

import client.api.AdminBackendClient;
import client.api.dto.response.UserResponse;
import client.api.dto.response.QuestionResponse;

import org.springframework.web.client.HttpClientErrorException;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class AdminDialogHandler {

    private final AdminBackendClient adminBackendClient;
    private final long telegramId;

    private AdminDialogState state = AdminDialogState.MAIN_MENU;

    public AdminDialogHandler(
            AdminBackendClient adminBackendClient,
            long telegramId
    ) {
        this.adminBackendClient = adminBackendClient;
        this.telegramId = telegramId;
    }

    public AdminDialogResponse handleMessage(String message) {

        if (message == null || message.isBlank()) {
            return new AdminDialogResponse(
                    "Please enter a command.",
                    false
            );
        }

        String input = message.trim();

        if (state == AdminDialogState.WAITING_FOR_LOGIN_PASSWORD) {
            state = AdminDialogState.MAIN_MENU;
            return login(input);
        }

        if (state == AdminDialogState.WAITING_FOR_INITIAL_PASSWORD) {
            state = AdminDialogState.MAIN_MENU;
            return setInitialPassword(input);
        }

        String[] parts = input.split("\\|", -1);
        String command = parts[0].trim().toLowerCase();

        try {
            return switch (command) {

                // Authentication

                case "login" -> {
                    state = AdminDialogState.WAITING_FOR_LOGIN_PASSWORD;
                    yield new AdminDialogResponse(
                            "Enter your password:",
                            false
                    );
                }

                case "set-password" -> {
                    state = AdminDialogState.WAITING_FOR_INITIAL_PASSWORD;
                    yield new AdminDialogResponse(
                            "Enter your new password:",
                            false
                    );
                }

                case "logout" -> logout();

                // Users

                case "users" -> showAllUsers();

                case "user" -> readUser(parts);

                case "create-user" -> createUser(parts);

                case "update-user" -> updateUser(parts);

                case "delete-user" -> deleteUser(parts);

                // Questions

                case "questions" -> showAllQuestions();

                case "question" -> readQuestion(parts);

                case "create-question" -> createQuestion(parts);

                case "update-question" -> updateQuestion(parts);

                case "delete-question" -> deleteQuestion(parts);

                // Other

                case "h", "help" -> showHelp();

                case "q", "quit" -> new AdminDialogResponse(
                        "Goodbye!",
                        true
                );

                default -> new AdminDialogResponse(
                        "Unknown command. Enter 'h' to see available commands.",
                        false
                );
            };

        } catch (HttpClientErrorException.Unauthorized e) {

            adminBackendClient.clearAuthentication();

            return new AdminDialogResponse(
                    "Your session has expired or is invalid. Please log in again.",
                    false
            );

        } catch (HttpClientErrorException e) {

            return new AdminDialogResponse(
                    extractErrorMessage(e),
                    false
            );

        } catch (IllegalStateException e) {

            return new AdminDialogResponse(
                    "You are not authenticated. Please log in again.",
                    false
            );

        } catch (IllegalArgumentException e) {

            return new AdminDialogResponse(
                    "Invalid command arguments: " + e.getMessage(),
                    false
            );
        }
    }

    // =====================================================
    // Authentication
    // =====================================================

    private AdminDialogResponse login(String password) {
        try {
            adminBackendClient.login(telegramId, password);

            return new AdminDialogResponse(
                    "Successfully logged in!",
                    false
            );

        } catch (HttpClientErrorException e) {
            return new AdminDialogResponse(
                    extractErrorMessage(e),
                    false
            );
        } catch (IllegalStateException e) {
            return new AdminDialogResponse(
                    e.getMessage(),
                    false
            );
        }
    }

    private AdminDialogResponse setInitialPassword(String password) {
        try {
            adminBackendClient.setPassword(telegramId, password);

            return new AdminDialogResponse(
                    "Password successfully set. You can now log in.",
                    false
            );

        } catch (HttpClientErrorException e) {
            return new AdminDialogResponse(
                    extractErrorMessage(e),
                    false
            );
        }
    }

    private AdminDialogResponse logout() {
        adminBackendClient.logout();

        return new AdminDialogResponse(
                "Successfully logged out.",
                false
        );
    }

    // =====================================================
    // Users
    // =====================================================

    private AdminDialogResponse showAllUsers() {

        List<UserResponse> users =
                adminBackendClient.readAllUsers();

        if (users.isEmpty()) {
            return new AdminDialogResponse(
                    "There are no users.",
                    false
            );
        }

        StringBuilder result = new StringBuilder(
                "========== USERS ==========\n"
        );

        for (UserResponse user : users) {
            result.append(formatUser(user)).append("\n");
        }

        return new AdminDialogResponse(result.toString(), false);
    }

    private AdminDialogResponse readUser(String[] parts) {
        requireArguments(parts, 2);

        long id = Long.parseLong(parts[1]);

        UserResponse user = adminBackendClient.readUser(id);

        return new AdminDialogResponse(formatUser(user), false);
    }

    private AdminDialogResponse createUser(String[] parts) {
        requireArguments(parts, 4);

        adminBackendClient.createFakeUser(
                parts[1],
                parts[2],
                Integer.parseInt(parts[3])
        );

        return new AdminDialogResponse(
                "Fake user successfully created.",
                false
        );
    }

    private AdminDialogResponse updateUser(String[] parts) {
        requireArguments(parts, 7);

        adminBackendClient.updateUser(
                Long.parseLong(parts[1]),
                parts[2],
                parts[3],
                Integer.parseInt(parts[4]),
                Boolean.parseBoolean(parts[5]),
                Boolean.parseBoolean(parts[6])
        );

        return new AdminDialogResponse(
                "User successfully updated.",
                false
        );
    }

    private AdminDialogResponse deleteUser(String[] parts) {
        requireArguments(parts, 2);

        adminBackendClient.deleteUser(
                Long.parseLong(parts[1])
        );

        return new AdminDialogResponse(
                "User successfully deleted.",
                false
        );
    }

    private String formatUser(UserResponse user) {
        return """
                Telegram ID: %d
                Username: %s
                Nickname: %s
                Total score: %d
                Admin: %s
                Real user: %s
                --------------------------
                """.formatted(
                user.userId(),
                user.username(),
                user.nickname(),
                user.totalScore(),
                user.isAdmin(),
                user.isUserReal()
        );
    }

    // =====================================================
    // Questions
    // =====================================================

    private AdminDialogResponse showAllQuestions() {

        List<QuestionResponse> questions =
                adminBackendClient.readAllQuestions();

        if (questions.isEmpty()) {
            return new AdminDialogResponse(
                    "There are no questions.",
                    false
            );
        }

        StringBuilder result = new StringBuilder(
                "========== QUESTIONS ==========\n"
        );

        for (QuestionResponse question : questions) {
            result.append(formatQuestion(question))
                    .append("\n");
        }

        return new AdminDialogResponse(result.toString(), false);
    }

    private AdminDialogResponse readQuestion(String[] parts) {
        requireArguments(parts, 2);

        QuestionResponse question =
                adminBackendClient.readQuestion(
                        Long.parseLong(parts[1])
                );

        return new AdminDialogResponse(
                formatQuestion(question),
                false
        );
    }

    private AdminDialogResponse createQuestion(String[] parts) {
        requireArguments(parts, 4);

        String text = parts[1];

        List<String> answers = Arrays.asList(
                parts[2].split(";", -1)
        );

        Set<Integer> correctIndexes =
                parseIndexes(parts[3]);

        int size = answers.size();
        boolean indexesSizeIsValid = correctIndexes.stream()
                .allMatch(i -> i >= 0 && i < size);

        if (!indexesSizeIsValid)
            return new AdminDialogResponse(
                    "Question indexes are out of range: between 0 and " + (size - 1),
                    false
            );

        adminBackendClient.createQuestion(
                text,
                answers,
                correctIndexes
        );

        return new AdminDialogResponse(
                "Question successfully created.",
                false
        );
    }

    private AdminDialogResponse updateQuestion(String[] parts) {
        requireArguments(parts, 5);

        long id = Long.parseLong(parts[1]);
        String text = parts[2];

        List<String> answers = Arrays.asList(
                parts[3].split(";", -1)
        );

        Set<Integer> correctIndexes =
                parseIndexes(parts[4]);

        adminBackendClient.updateQuestion(
                id,
                text,
                answers,
                correctIndexes
        );

        return new AdminDialogResponse(
                "Question successfully updated.",
                false
        );
    }

    private AdminDialogResponse deleteQuestion(String[] parts) {
        requireArguments(parts, 2);

        adminBackendClient.deleteQuestion(
                Long.parseLong(parts[1])
        );

        return new AdminDialogResponse(
                "Question successfully deleted.",
                false
        );
    }

    private String formatQuestion(QuestionResponse question) {
        StringBuilder result = new StringBuilder();

        result.append("ID: ")
                .append(question.id())
                .append("\nQuestion: ")
                .append(question.text())
                .append("\nAnswers:\n");

        for (int i = 0; i < question.answers().size(); i++) {
            result.append(i)
                    .append(": ")
                    .append(question.answers().get(i))
                    .append("\n");
        }

        result.append("Correct answer indexes: ")
                .append(question.correctAnswerIndexes())
                .append("\n--------------------------");

        return result.toString();
    }

    // =====================================================
    // Helpers
    // =====================================================

    private Set<Integer> parseIndexes(String input) {
        return Arrays.stream(input.split(";"))
                .map(String::trim)
                .map(Integer::parseInt)
                .collect(Collectors.toSet());
    }

    private void requireArguments(String[] parts, int expected) {
        if (parts.length != expected) {
            throw new IllegalArgumentException(
                    "Expected " + (expected - 1) +
                            " arguments, but received " +
                            (parts.length - 1) + "."
            );
        }
    }

    private String extractErrorMessage(
            HttpClientErrorException e
    ) {
        try {
            com.fasterxml.jackson.databind.JsonNode json =
                    new com.fasterxml.jackson.databind.ObjectMapper()
                            .readTree(e.getResponseBodyAsString());

            if (json.hasNonNull("message")) {
                return json.get("message").asText();
            }

        } catch (Exception ignored) {
        }

        return "HTTP " + e.getStatusCode().value()
                + ": " + e.getStatusText();
    }

    private AdminDialogResponse showHelp() {
        return new AdminDialogResponse("""
                ===== ADMIN CONSOLE =====

                Authentication:
                login
                set-password
                logout

                Users:
                users
                user|userId
                create-user|username|nickname|score
                update-user|id|username|nickname|score|isAdmin|isReal
                delete-user|userId

                Questions:
                questions
                question|id
                create-question|text|answer1;answer2;answer3|correctIndexes
                update-question|id|text|answer1;answer2;answer3|correctIndexes
                delete-question|id

                Other:
                h - help
                q - quit

                Correct answer indexes start at 0.
                """, false);
    }
}
