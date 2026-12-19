package client.dialog;

import client.api.AdminBackendClient;
import client.api.dto.response.UserResponse;
import client.api.dto.response.QuestionResponse;

import org.springframework.web.client.HttpClientErrorException;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Обработчик админского диалога с пользователем Telegram.
 *
 * Отвечает за обработку команд, взаимодействие с backend,
 * аутентификацию админа, управление пользователями и вопросами.
 *
 * Поддерживает несколько состояний диалога, в частности ожидание ввода
 * пароля при авторизации или установке первоначального пароля.
 *
 * Все запросы к backend выполняются через {@link AdminBackendClient}.
 */
public class AdminDialogHandler {

    private final AdminBackendClient adminBackendClient;
    private final long telegramId;

    /// Текущее состояние админского диалога
    private AdminDialogState state = AdminDialogState.MAIN_MENU;

    /**
     * Создаёт хэндлер.
     *
     * Сохраняет backend-клиент для выполнения операций
     * и Telegram ID админа для идентификации.
     *
     * @param adminBackendClient клиент для взаимодействия с backend
     * @param telegramId Telegram ID админа
     */
    public AdminDialogHandler(
            AdminBackendClient adminBackendClient,
            long telegramId
    ) {
        this.adminBackendClient = adminBackendClient;
        this.telegramId = telegramId;
    }

    /**
     * Принимает сообщение админа и передаёт его соответствующему
     * обработчику в зависимости от текущего состояния диалога.
     *
     * Если сообщение равно null или содержит только пробелы,
     * возвращает просьбу ввести команду.
     *
     * Удаляет пробелы в начале и конце сообщения.
     *
     * Если диалог находится в одном из состояний ожидания пароля,
     * передаёт введённый текст соответствующему методу:
     *     {WAITING_FOR_LOGIN_PASSWORD} — авторизация администратора;
     *     {WAITING_FOR_INITIAL_PASSWORD} — установка первоначального пароля.
     *
     * В остальных случаях разбирает команду и передаёт управление
     * соответствующему обработчику:
     *     команды аутентификации;
     *     команды управления пользователями;
     *     команды управления вопросами;
     *     команды отображения справки и завершения диалога.
     *
     * Обрабатывает исключения, возникающие при взаимодействии с backend,
     * и преобразует их в сообщения для пользователя.
     *
     * При истечении или недействительности сессии очищает данные аутентификации.
     *
     * @param message сообщение пользователя
     * @return ответ административного диалога с результатом выполнения команды
     *         или сообщением об ошибке
     */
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

                case "archive-user" -> archiveUser(parts);

                case "restore-user" -> restoreUser(parts);

                // Questions

                case "questions" -> showAllQuestions();

                case "question" -> readQuestion(parts);

                case "create-question" -> createQuestion(parts);

                case "update-question" -> updateQuestion(parts);

                case "archive-question" -> archiveQuestion(parts);

                case "restore-question" -> restoreQuestion(parts);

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

    /**
     * Выполняет авторизацию администратора через backend.
     *
     * Передаёт Telegram ID админа и введённый пароль
     * админской части backend.
     *
     * При успешной авторизации возвращает сообщение об успешном входе.
     * Если backend отклоняет авторизацию или возникает ошибка состояния,
     * возвращает соответствующее сообщение об ошибке.
     *
     * @param password пароль администратора
     * @return ответ с результатом авторизации или сообщением об ошибке
     */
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

    /**
     * Устанавливает первоначальный пароль админа.
     *
     * Передаёт Telegram ID админа и новый пароль в backend.
     *
     * При успешной установке возвращает сообщение о том, что пароль сохранён
     * и теперь можно выполнить авторизацию.
     *
     * При ошибке backend возвращает соответствующее сообщение.
     *
     * @param password новый пароль администратора
     * @return ответ с результатом установки пароля или сообщением об ошибке
     */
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

    /**
     * Завершает текущую сессию админа.
     *
     * Вызывает метод logout() backend-клиента для очистки данных аутентификации.
     *
     * @return ответ с подтверждением успешного выхода
     */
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

    /**
     * Получает список всех пользователей из backend
     * и формирует сообщение для его отображения администратору.
     *
     * Если список пользователей пуст, возвращает соответствующее сообщение.
     *
     * В противном случае формирует список пользователей,
     * используя formatUser(UserResponse) для форматирования каждого пользователя.
     *
     * @return ответ со списком пользователей или сообщением об их отсутствии
     */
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

    /**
     * Получает информацию о пользователе по его ид.
     *
     * Проверяет количество переданных аргументов, преобразует ид
     * в long и запрашивает соответствующего килента через backend.
     *
     * @param parts массив частей команды, содержащий команду и идентификатор пользователя
     * @return ответ с информацией о найденном пользователе
     * @throws IllegalArgumentException если передано неправильное количество аргументов
     *                                   или идентификатор не удалось преобразовать в число
     */
    private AdminDialogResponse readUser(String[] parts) {
        requireArguments(parts, 2);

        long id = Long.parseLong(parts[1]);

        UserResponse user = adminBackendClient.readUser(id);

        return new AdminDialogResponse(formatUser(user), false);
    }

    /**
     * Создаёт фейк-клиента через backend.
     *
     * Извлекает из команды имя пользователя, ник и количество баллов.
     * Проверяет количество аргументов и преобразует значение баллов в int.
     *
     * После успешного создания возвращает подтверждающее сообщение.
     *
     * @param parts массив частей команды:
     *              команда, username, nickname, score
     * @return ответ с подтверждением создания пользователя
     * @throws IllegalArgumentException если количество аргументов некорректно
     *                                   или значение баллов не является числом
     */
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

    /**
     * Обновляет информацию о существующем юзере через backend.
     *
     * Извлекает из команды ид пользователя, имя, никнейм,
     * количество баллов и признак админа.
     *
     * @param parts массив частей команды:
     *              команда, userId, username, nickname, score, isAdmin
     * @return ответ с подтверждением обновления пользователя
     * @throws IllegalArgumentException если количество аргументов некорректно
     *                                   или числовое значение не удалось преобразовать
     */
    private AdminDialogResponse updateUser(String[] parts) {
        requireArguments(parts, 6);

        adminBackendClient.updateUser(
                Long.parseLong(parts[1]),
                parts[2],
                parts[3],
                Integer.parseInt(parts[4]),
                Boolean.parseBoolean(parts[5])
        );

        return new AdminDialogResponse(
                "User successfully updated.",
                false
        );
    }

    /**
     * Архивирует юзера по его ид через backend.
     *
     * Проверяет количество аргументов, преобразует идентификатор
     * в long и передаёт его backend. Фактический способ архивации -
     * ответственность бэкенда.
     *
     * @param parts массив частей команды, содержащий команду и идентификатор пользователя
     * @return ответ с подтверждением архивации пользователя
     * @throws IllegalArgumentException если количество аргументов некорректно
     *                                   или идентификатор не является числом
     */
    private AdminDialogResponse archiveUser(String[] parts) {
        requireArguments(parts, 2);

        adminBackendClient.archiveUser(
                Long.parseLong(parts[1])
        );

        return new AdminDialogResponse(
                "User successfully archived.",
                false
        );
    }

    /**
     * Восстанавливает юзера из архива по его ид через backend.
     *
     * @param parts массив частей команды, содержащий команду и идентификатор пользователя
     * @return ответ с подтверждением восстановления пользователя
     * @throws IllegalArgumentException если количество аргументов некорректно
     *                                   или идентификатор не является числом
     */
    private AdminDialogResponse restoreUser(String[] parts){
        requireArguments(parts, 2);

        adminBackendClient.restoreUser(
                Long.parseLong(parts[1])
        );

        return new AdminDialogResponse(
                "User successfully restored.",
                false
        );
    }

    /**
     * Формирует текстовое представление пользователя.
     *
     * Включает ид, имя пользователя, ник,
     * количество набранных баллов, признак админа
     * и признак реального клиента.
     *
     * @param user объект с информацией о пользователе
     * @return отформатированная строка с информацией о пользователе
     */
    private String formatUser(UserResponse user) {
        return """
                User ID: %d
                Username: %s
                Nickname: %s
                Total score: %d
                Admin: %s
                Real user: %s
                Status: %s
                --------------------------
                """.formatted(
                user.userId(),
                user.username(),
                user.nickname(),
                user.totalScore(),
                user.isAdmin(),
                user.isUserReal(),
                user.archivedAt() == null
                        ? "Active"
                        : "Archived at " + user.archivedAt()
        );
    }

    // =====================================================
    // Questions
    // =====================================================

    /**
     * Получает список всех доступных админу вопросов из бэкенда
     * и формирует сообщение для их отображения.
     *
     * Если список вопросов пуст, возвращает соответствующее сообщение.
     *
     * Или формирует список вопросов,
     * используя formatQuestion(QuestionResponse) для форматирования каждого вопроса.
     *
     * @return ответ со списком вопросов или сообщением об их отсутствии
     */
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

    /**
     * Получает вопрос по его ид через бэкенд.
     *
     * Проверяет количество переданных аргументов, преобразует ид
     * в long и запрашивает соответствующий вопрос.
     *
     * @param parts массив частей команды, содержащий команду и идентификатор вопроса
     * @return ответ с информацией о найденном вопросе
     * @throws IllegalArgumentException если передано неправильное количество аргументов
     *                                   или идентификатор не удалось преобразовать в число
     */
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

    /**
     * Создаёт новый вопрос через бэкенд.
     *
     * Извлекает из команды текст вопроса, варианаты ответов
     * и индексы правильных ответов.
     *
     * Варианты ответов разделяются символом ';'.
     * Индексы правильных ответов идут в строку без пробелов
     *
     * Проверяет, что все индексы правильных ответов находятся
     * в допустимом диапазоне от 0 до количества вариантов ответа - 1.
     *
     * Если хотя бы один индекс выходит за допустимые границы,
     * возвращает сообщение об ошибке без обращения к бэкенду.
     *
     * При успешной проверке передаёт данные на бэкенд для создания вопроса.
     *
     * @param parts массив частей команды:
     *              команда, текст вопроса, варианты ответов, индексы правильных ответов
     * @return ответ с подтверждением создания вопроса или сообщением о некорректных индексах
     * @throws IllegalArgumentException если количество аргументов некорректно
     *                                   или индекс не удалось преобразовать в число
     */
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

    /**
     * Обновляет существующий вопрос через бэкенд.
     *
     * Получает идентификатор вопроса, новый текст, варианты ответов
     * и индексы правильных ответов.
     *
     * Варианты ответов разделяются символом ';'.
     * Индексы правильных ответов передаются в строку без пробелов
     *
     * Передаёт полученные данные backend для обновления вопроса.
     *
     * @param parts массив частей команды:
     *              команда, идентификатор, текст вопроса,
     *              варианты ответов, индексы правильных ответов
     * @return ответ с подтверждением обновления вопроса
     * @throws IllegalArgumentException если количество аргументов некорректно
     *                                   или числовое значение не удалось преобразовать
     */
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

    /**
     * Удаляет вопрос через бэкенд.
     *
     * Проверяет количество аргументов и преобразует ид вопроса
     * в long.
     *
     * Передаёт ид бэкенду для удаления вопроса.
     * Фактический способ удаления - ответственность бэкенда.
     *
     * @param parts массив частей команды, содержащий команду и ид вопроса
     * @return ответ с подтверждением удаления вопроса
     * @throws IllegalArgumentException если количество аргументов некорректно
     *                                   или ид не является числом
     */
    private AdminDialogResponse archiveQuestion(String[] parts) {
        requireArguments(parts, 2);

        adminBackendClient.archiveQuestion(
                Long.parseLong(parts[1])
        );

        return new AdminDialogResponse(
                "Question successfully archived.",
                false
        );
    }

    private AdminDialogResponse restoreQuestion(String[] parts){
        requireArguments(parts, 2);

        adminBackendClient.restoreQuestion(
                Long.parseLong(parts[1])
        );

        return new AdminDialogResponse(
                "Question successfully restored.",
                false
        );
    }

    /**
     * Формирует текстовое представление вопроса.
     *
     * Включает идентификатор, текст вопроса, пронумерованные варианты ответов
     * и индексы правильных ответов.
     *
     * Нумерация вариантов ответов начинается с 0,
     * поскольку индексы используются при проверке правильности ответа.
     *
     * @param question объект с информацией о вопросе
     * @return отформатированная строка с текстом вопроса и его ответами
     */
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
                .append(question.correctAnswerIndexes());

        result.append("\nStatus: ")
                .append(question.archivedAt() == null
                        ? "Active"
                        : "Archived at " + question.archivedAt())
                .append("\n--------------------------");

        return result.toString();
    }

    // Helpers

    /**
     * Преобразует строку с индексами правильных ответов
     * в множество целых чисел.
     *
     * Разделяет входную строку по символу ';',
     * удаляет пробелы в начале и конце каждого элемента
     * и преобразует каждый элемент в Int
     *
     * Для хранения используется Set, поэтому повторяющиеся индексы
     * не дублируются.
     *
     * @param input строка с индексами правильных ответов, разделёнными ';'
     * @return множество индексов правильных ответов
     * @throws NumberFormatException если один из элементов не является целым числом
     */
    private Set<Integer> parseIndexes(String input) {
        return Arrays.stream(input.split(";"))
                .map(String::trim)
                .map(Integer::parseInt)
                .collect(Collectors.toSet());
    }

    /**
     * Проверяет количество аргументов переданной команды.
     *
     * Сравнивает фактическое количество частей команды
     * с ожидаемым количеством.
     *
     * Если количество не совпадает, выбрасывает исключение
     * с указанием ожидаемого и фактического количества аргументов.
     *
     * @param parts массив частей команды, включая название команды
     * @param expected ожидаемое общее количество частей команды,
     *                 включая название команды
     * @throws IllegalArgumentException если количество частей команды
     *                                   не соответствует ожидаемому
     */
    private void requireArguments(String[] parts, int expected) {
        if (parts.length != expected) {
            throw new IllegalArgumentException(
                    "Expected " + (expected - 1) +
                            " arguments, but received " +
                            (parts.length - 1) + "."
            );
        }
    }

    /**
     * Извлекает понятное сообщение об ошибке из HTTP-ответа бьэкенда.
     *
     * Пытается разобрать тело HTTP-ответа
     *
     * Если поле message отсутствует, формирует стандартное сообщение с HTTP-кодом и описанием статуса.
     *
     * @param e исключение, содержащее HTTP-ответ с ошибкой
     * @return сообщение об ошибке из backend или стандартное HTTP-сообщение
     */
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

    /**
     * Формирует справочное сообщение с перечнем доступных административных команд.
     *
     * Справка содержит команды для:
     *     авторизации и завершения сессии;
     *     управления пользователями;
     *     управления вопросами;
     *     отображения справки и завершения диалога.
     *
     * Еще содержит описание формата аргументов команд
     * и правила указания индексов правильных ответов.
     *
     * @return ответ с перечнем административных команд и их аргументов
     */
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
                update-user|userId|username|nickname|score|isAdmin
                archive-user|userId
                restore-user|userId

                Questions:
                questions
                question|id
                create-question|text|answer1;answer2;answer3;...|correctIndex1;correctIndex2;...
                update-question|id|text|answer1;answer2;answer3;...|correctIndex1;correctIndex2;...
                archive-question|id
                restore-question|id

                Other:
                h - help
                q - quit

                Correct answer indexes start at 0.
                """, false);
    }
}
