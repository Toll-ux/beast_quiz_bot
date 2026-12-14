package client.dialog;

import client.api.BackendApiException;
import client.api.BackendUnavailableException;
import client.api.QuizBackendClient;
import client.api.dto.response.*;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

public class DialogHandler {

    private final QuizBackendClient quizBackendClient;
    private final long telegramId;

    /// При создании устанавливает состояние ожидания команды от пользователя
    private DialogState state = DialogState.MAIN_MENU;

    private long currentQuestionId;
    private int currentQuestionAnswersCount;

    /// Запрашивается один раз при переходе в WAITING_FOR_QUESTION_COUNT и задаёт верхнюю границу длины квиза
    private int availableQuestionCount;

    public DialogHandler(
            QuizBackendClient quizBackendClient,
            long telegramId
    ) {
        this.quizBackendClient = quizBackendClient;
        this.telegramId = telegramId;
    }

    /**
     * Принимает сообщение пользователя, проверяет его наличие и передаёт
     * введённый текст на обработку в соответствии с текущим состоянием диалога.
     *
     * Если сообщение равно null, возвращает просьбу отправить его повторно.
     * В противном случае удаляет пробелы в начале и конце сообщения и вызывает
     * соответствующий метод-обработчик:
     *     {MAIN_MENU} — обработка команды главного меню;
     *     {WAITING_FOR_QUESTION_COUNT} — обработка введённого количества вопросов;
     *     {ANSWERING_QUESTION} — обработка ответа на текущий вопрос.
     *
     * @param message сообщение, полученное от пользователя
     * @return ответ диалога, сформированный соответствующим методом-обработчиком,
     *         или просьба повторно отправить сообщение, если {@code message == null}
     */
    public DialogResponse handleMessage(String message) {
        /// Если пользователь отправил пустую строку - просит отправить сообщение повторно
        if (message == null) {
            return new DialogResponse(
                    "Please enter a message.",
                    false
            );
        }

        String input = message.trim();

        return switch (state) {
            case MAIN_MENU -> handleMainMenu(input);
            case WAITING_FOR_QUESTION_COUNT ->
                    handleQuestionCount(input);
            case ANSWERING_QUESTION ->
                    handleAnswer(input);
        };
    }

    /**
     * Обрабатывает сообщение пользователя в состоянии MAIN_MENU,
     * когда пользователь не находится в процессе прохождения или запуска квиза.
     * В зависимости от введённой команды выполняет соответствующее действие:
     *     {p} — запрашивает у backend количество доступных вопросов, переводит диалог
     *     в состояние {@code WAITING_FOR_QUESTION_COUNT} и запрашивает желаемое
     *     количество вопросов с указанием допустимого диапазона. Если backend недоступен
     *     или вопросов нет, диалог остаётся в состоянии {@code MAIN_MENU};
     *     {l} — вызывает {@link #showLeaderboard()} для отображения таблицы лидеров;
     *     {h} — вызывает {@link #showHelp()} для отображения справочной информации;
     *     {q} — возвращает прощальное сообщение и устанавливает признак
     *     завершения диалога;
     *     любая другая команда — возвращает сообщение о неизвестной команде
     *     и предлагает повторить ввод.
     *
     * @param input сообщение пользователя после удаления пробелов в начале и конце
     * @return ответ диалога, соответствующий введённой команде
     */
    private DialogResponse handleMainMenu(String input) {
        return switch (input.toLowerCase()) {
            case "p" -> {
                /// Количество доступных вопросов запрашивается один раз, чтобы сразу показать границы и проверять ввод локально
                try {
                    availableQuestionCount =
                            quizBackendClient.getQuestionCount().availableQuestionCount();
                } catch (BackendApiException | BackendUnavailableException e) {
                    yield handleBackendError(e, "loading the quiz length limit");
                }

                if (availableQuestionCount <= 0) {
                    yield new DialogResponse(
                            "There are no questions available yet. Please try again later.",
                            false
                    );
                }

                state = DialogState.WAITING_FOR_QUESTION_COUNT;
                yield new DialogResponse(
                        "Please enter the desired quiz length (1 to "
                                + availableQuestionCount + "):",
                        false
                );
            }

            case "l" -> showLeaderboard();

            case "h" -> showHelp();

            case "q" -> new DialogResponse(
                    "Goodbye!",
                    true
            );

            default -> new DialogResponse(
                    "Unknown command. Please enter p, l, h, or q.",
                    false
            );
        };
    }

    /**
     * Обрабатывает сообщение пользователя в состоянии
     * WAITING_FOR_QUESTION_COUNT, когда ожидается ввод желаемого
     * количества вопросов для квиза.
     * Проверяет, можно ли преобразовать введённое сообщение в целое число.
     * Если преобразование невозможно, возвращает просьбу ввести целое число.
     *
     * Затем проверяет, что число попадает в диапазон от 1 до количества доступных
     * вопросов, полученного при переходе в это состояние. Проверка выполняется
     * локально, без обращения к backend.
     *
     * При успешной проверке отправляет запрос на запуск квиза в backend.
     * Если backend возвращает ошибку или недоступен, формирует соответствующее
     * сообщение с помощью handleBackendError(RuntimeException, String).
     *
     * После успешного запуска квиза переводит диалог в состояние
     * ANSWERING_QUESTION и запрашивает первый вопрос для отображения
     * пользователю.
     *
     * @param input сообщение пользователя после удаления пробелов в начале и конце
     * @return ответ с просьбой ввести корректное количество вопросов,
     *         сообщением об ошибке backend или первым вопросом квиза
     */
    private DialogResponse handleQuestionCount(String input) {
        int questionCount;

        try {
            questionCount = Integer.parseInt(input);
        } catch (NumberFormatException e) {
            return new DialogResponse(
                    "Please enter a valid number from 1 to "
                            + availableQuestionCount + ".",
                    false
            );
        }

        if (questionCount <= 0 || questionCount > availableQuestionCount) {
            return new DialogResponse(
                    "Please enter a number from 1 to "
                            + availableQuestionCount + ".",
                    false
            );
        }

        try {
            quizBackendClient.startQuiz(telegramId, questionCount);

        } catch (BackendApiException | BackendUnavailableException e) {
            return handleBackendError(e, "starting the quiz");
        }

        /// Переход в режим ответа на вопрос - после удачного начала пользователю сразу показывают первый.
        state = DialogState.ANSWERING_QUESTION;

        return getCurrentQuestionMessage();
    }

    /**
     * Получает текущий вопрос квиза из backend и формирует сообщение
     * для его отображения пользователю.
     *
     * При ошибке получения вопроса возвращает соответствующее сообщение,
     * сформированное методом handleBackendError(RuntimeException, String).
     *
     * При успешном получении вопроса сохраняет его идентификатор и количество
     * вариантов ответа для последующей обработки пользовательского ввода.
     * Формирует текст вопроса, нумерует варианты ответов и предлагает пользователю
     * ввести номер или номера выбранных вариантов.
     *
     * @return ответ диалога с текстом вопроса и пронумерованными вариантами ответа,
     *         просьбой ввести выбранные номера или сообщением об ошибке backend
     */
    private DialogResponse getCurrentQuestionMessage() {
        GetCurrentQuestionViewResponse question;
        try {
            question = quizBackendClient.getCurrentQuestion(telegramId);
        } catch (BackendApiException | BackendUnavailableException e) {
            return handleBackendError(e, "fetching the question");
        }

        currentQuestionId = question.questionId();
        currentQuestionAnswersCount = question.answers().size();

        /// Класс, который позволяет эффективно работать с изменяемыми строками
        StringBuilder message = new StringBuilder();

        /// Формирование текста вопроса
        message.append(question.text()).append("\n\n");

        for (int i = 0; i < currentQuestionAnswersCount; i++) {
            message.append(i + 1)
                    .append(": ")
                    .append(question.answers().get(i))
                    .append("\n");
        }

        message.append(
                "\nEnter the number(s) of your answer. "
//                        + "For multiple answers, separate numbers with spaces."
        );

        return new DialogResponse(message.toString(), false);
    }

    /**
     * Обрабатывает сообщение пользователя в состоянии ANSWERING_QUESTION,
     * когда ожидается ввод ответа на текущий вопрос квиза.
     *
     * Преобразует введённый текст в множество выбранных вариантов ответа
     * с помощью parseAnswers(String, int). Если формат ввода некорректен
     * или множество ответов пустое, возвращает просьбу повторно ввести номера
     * вариантов ответа.
     *
     * При корректном вводе отправляет выбранные варианты в backend для проверки.
     * Если при выполнении запроса возникает ошибка, формирует соответствующее
     * сообщение с помощью handleBackendError(RuntimeException, String).
     *
     * После получения результата проверки формирует сообщение о правильности
     * ответа и, в случае неправильного ответа, отображает правильные варианты.
     *
     * Если текущий вопрос был последним, завершает квиз, получает итоговые
     * результаты, переводит диалог в состояние MAIN_MENU и отображает
     * набранные баллы. В противном случае запрашивает и отображает следующий вопрос.
     *
     * @param input сообщение пользователя после удаления пробелов в начале и конце
     * @return ответ диалога с результатом проверки ответа и следующим вопросом,
     *         итоговыми результатами завершённого квиза, просьбой исправить ввод
     *         или сообщением об ошибке backend
     */
    private DialogResponse handleAnswer(String input) {
        Set<Integer> chosenAnswers;

        try {
            chosenAnswers = parseAnswers(input, currentQuestionAnswersCount);

            if (chosenAnswers.isEmpty()) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException e) {
            return new DialogResponse(
                    "Invalid answer. Please enter the answer numbers.",
                    false
            );
        }

        AnswerQuestionResponse result;
        try {
            result = quizBackendClient.answerQuestion(
                    telegramId,
                    (int) currentQuestionId,
                    chosenAnswers
            );
        } catch (BackendApiException | BackendUnavailableException e) {
            return handleBackendError(e, "submitting your answer");
        }

        /// Формирование текста результата ответа на вопрос
        StringBuilder message = new StringBuilder();

        if (result.correct()) {
            message.append("Good job, you answered correctly!\n");
        } else {
            message.append("Incorrect! The correct answers were: ")
                    .append(
                            result.correctAnswers().stream()
                                    .map(n -> n + 1)
                                    .map(String::valueOf)
                                    .collect(Collectors.joining(", "))
                    )
                    .append("\n");
        }

        /// Завершение квиза, если вопрос был последний
        if (result.finished()) {
            FinishQuizResponse finishResult;
            try {
                finishResult = quizBackendClient.finishQuiz(telegramId);
            } catch (BackendApiException | BackendUnavailableException e) {
                return handleBackendError(e, "finishing the quiz");
            }

            state = DialogState.MAIN_MENU;

            message.append("\nQuiz completed!")
                    .append("\nYour quiz score: ")
                    .append(finishResult.quizScore())
                    .append("\nYour total score: ")
                    .append(finishResult.userTotalScore())
                    .append("\n\n");

            message.append("Choose an action: p, l, h, or q.");

            return new DialogResponse(message.toString(), false);
        }

        /// Запрос следующего вопроса, если нынешний не был последним

        message.append("\n");

        DialogResponse nextQuestion = getCurrentQuestionMessage();
        message.append(nextQuestion.message());

        return new DialogResponse(message.toString(), false);
    }

    /**
     * Преобразует введённый пользователем ответ в множество индексов
     * выбранных вариантов ответа.
     *
     * Разделяет введённую строку по пробелам и запятым, после чего
     * обрабатывает каждую цифру отдельно. Проверяет, что каждая цифра
     * находится в диапазоне от 1 до currentQuestionAnswersCount
     * включительно. Для хранения в результате преобразует номер варианта
     * в индекс, вычитая единицу.
     *
     * Повторяющиеся номера вариантов не дублируются, поскольку результат
     * хранится в Set.
     *
     * @param input строка с номерами выбранных вариантов ответа
     * @param currentQuestionAnswersCount количество доступных вариантов ответа
     * @return множество индексов выбранных вариантов в диапазоне
     *         от 0 до currentQuestionAnswersCount - 1
     * @throws NumberFormatException если ввод содержит символы, отличные от цифр,
     *         или номер варианта выходит за допустимые границы
     */
    private Set<Integer> parseAnswers(String input, int currentQuestionAnswersCount) {
        Set<Integer> result = new HashSet<>();

        String[] parts = input.trim().split("[\\s,]+");

        for (String part : parts) {
            if (part.matches("\\d+")) {
                for (char digit : part.toCharArray()) {
                    int answerNumber = Character.getNumericValue(digit);

                    if (answerNumber < 1 || answerNumber > currentQuestionAnswersCount) {
                        throw new NumberFormatException();
                    }

                    result.add(answerNumber - 1);
                }
            } else {
                throw new NumberFormatException();
            }
        }

        return result;
    }

    /**
     * Получает доску лидеров из backend и формирует сообщение
     * для её отображения пользователю.
     *
     * Если при получении доски лидеров возникает ошибка, возвращает
     * соответствующее сообщение с помощью handleBackendError(RuntimeException, String).
     *
     * При успешном получении данных формирует список игроков с указанием
     * их места в рейтинге, никнейма и набранных баллов.
     *
     * @return ответ диалога с доской лидеров или сообщением об ошибке backend
     */
    private DialogResponse showLeaderboard() {
        GetLeaderboardResponse response;

        try{
            response = quizBackendClient.getLeaderboard(telegramId);
        } catch (BackendApiException | BackendUnavailableException e) {
            return handleBackendError(e, "loading the leaderboard");
        }

        StringBuilder message = new StringBuilder();
        message.append("---------------------------\n");
        message.append("This is our winners and you\n");

        for (LeaderboardResponseEntry entry : response.leaderboard()) {
            message.append(String.format(
                    "%-3s %-15s — %d points%n",
                    entry.place() + ".",
                    entry.nickname(),
                    entry.score()
            ));
        }

        message.append("---------------------------");

        return new DialogResponse(message.toString(), false);
    }

    /**
     * Формирует справочное сообщение с кратким описанием возможностей
     * квиз-бота и доступных команд.
     *
     * Сообщение содержит описание прохождения квиза и системы начисления
     * баллов, а также перечень команд:
     *     {p} — запуск квиза;
     *     {l} — отображение доски лидеров;
     *     {h} — отображение справки;
     *     {q} — завершение диалога.
     *
     * @return ответ диалога с описанием возможностей бота и доступных команд
     */
    private DialogResponse showHelp() {
        return new DialogResponse(
                "Hello and welcome to our quiz bot! You can choose how many questions " +
                        "you'd like to answer and get points " +
                        "for each correct answer. " +
                        "The points summarise in the leaderboard, " +
                        "where you can see other's players and your own rating!\n\n"

                        + "Available commands:\n"
                        + "p — play quiz\n"
                        + "l — show leaderboard\n"
                        + "h — help\n"
                        + "q — quit",
                false
        );
    }

    /**
     * Обрабатывает исключения, возникшие при взаимодействии с backend,
     * и преобразует их в соответствующие сообщения для пользователя.
     *
     * В зависимости от типа исключения и кода ошибки формирует сообщение:
     *     BackendUnavailableException — backend временно недоступен;
     *     BackendApiException с кодом {INVALID_ARGUMENT} —
     *     переданы некорректные данные;
     *     BackendApiException с кодом {INVALID_STATE} —
     *     действие невозможно в текущем состоянии квиза;
     *     BackendApiException с другим кодом —
     *     произошла внутренняя ошибка при выполнении операции;
     *     любое другое исключение —
     *     произошла непредвиденная ошибка.
     *
     * @param e исключение, возникшее при выполнении запроса к backend
     * @param operation описание операции, при выполнении которой произошла ошибка
     *                  (используется в сообщении о внутренней ошибке)
     * @return DialogResponse с сообщением об ошибке и признаком
     *         отсутствия запроса на завершение диалога
     */
    private DialogResponse handleBackendError(
            RuntimeException e,
            String operation
    ) {
        if (e instanceof BackendUnavailableException) {
            return new DialogResponse(
                    "The quiz service is temporarily unavailable. Please try again later.",
                    false
            );
        }

        if (e instanceof BackendApiException apiException) {
            return switch (apiException.getCode()) {
                case "INVALID_ARGUMENT" ->
                        new DialogResponse(
                                "The provided data is invalid. Please check your input.",
                                false
                        );

                case "INVALID_STATE" ->
                        new DialogResponse(
                                "This action is not available in the current quiz state.",
                                false
                        );

                default ->
                        new DialogResponse(
                                "An internal error occurred while " + operation + ". Please try again later.",
                                false
                        );
            };
        }

        return new DialogResponse(
                "An unexpected error occurred. Please try again later.",
                false
        );
    }
}
