
package client.dialog;

import client.api.BackendApiException;
import client.api.BackendUnavailableException;
import client.api.QuizBackendClient;
import client.api.dto.response.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DialogHandlerTest {

    private static final long TELEGRAM_ID = 12345L;
    private static final int AVAILABLE_QUESTIONS = 4;

    private QuizBackendClient quizBackendClient;
    private DialogHandler dialogHandler;

    @BeforeEach
    void setUp() {
        quizBackendClient = mock(QuizBackendClient.class);

        /// Команда p запрашивает у backend допустимую длину квиза
        when(quizBackendClient.getQuestionCount())
                .thenReturn(new AvailableQuestionCount(AVAILABLE_QUESTIONS));

        dialogHandler = new DialogHandler(quizBackendClient, TELEGRAM_ID);
    }

    // -------------------- MAIN MENU --------------------

    @DisplayName("Ответ на null сообщение")
    @Test
    void handleMessage_nullMessage_returnsRequestToEnterMessage() {
        DialogResponse response = dialogHandler.handleMessage(null);

        assertEquals("Please enter a message.", response.message());
        assertFalse(response.exitRequested());

        verifyNoInteractions(quizBackendClient);
    }

    @DisplayName("Ответ на ввод неизвестной команды")
    @Test
    void handleMessage_unknownCommand_returnsErrorMessage() {
        DialogResponse response = dialogHandler.handleMessage("x");

        assertEquals(
                "Unknown command. Please enter p, l, h, or q.",
                response.message()
        );
        assertFalse(response.exitRequested());

        verifyNoInteractions(quizBackendClient);
    }

    @DisplayName("Правильная работа команды q")
    @Test
    void handleMessage_quitCommand_returnsGoodbyeAndRequestsExit() {
        DialogResponse response = dialogHandler.handleMessage("q");

        assertEquals("Goodbye!", response.message());
        assertTrue(response.exitRequested());

        verifyNoInteractions(quizBackendClient);
    }

    @DisplayName("Правильная работа команды h")
    @Test
    void handleMessage_helpCommand_returnsHelpInformation() {
        DialogResponse response = dialogHandler.handleMessage("h");

        assertTrue(response.message().contains("Available commands:"));
        assertTrue(response.message().contains("play quiz"));
        assertFalse(response.exitRequested());

        verifyNoInteractions(quizBackendClient);
    }

    @DisplayName("Правильная обработка команды с лишними пробелами и верхним регистром")
    @Test
    void handleMessage_commandIsCaseInsensitiveAndTrimmed() {
        DialogResponse response = dialogHandler.handleMessage("  H  ");

        assertTrue(response.message().contains("Available commands:"));
        assertFalse(response.exitRequested());

        verifyNoInteractions(quizBackendClient);
    }

    @DisplayName("Смена состояния на WAITING_FOR_QUESTION_COUNT при вводе команды p")
    @Test
    void handleMessage_playCommand_switchesToQuestionCountState() {
        DialogResponse response = dialogHandler.handleMessage("p");

        assertEquals(
                "Please enter the desired quiz length (1 to 4):",
                response.message()
        );
        assertFalse(response.exitRequested());

        verify(quizBackendClient).getQuestionCount();
        verifyNoMoreInteractions(quizBackendClient);
    }

    @DisplayName("Команда p при пустой базе вопросов не меняет состояние")
    @Test
    void handleMessage_playCommand_noQuestionsAvailable_staysInMainMenu() {
        when(quizBackendClient.getQuestionCount())
                .thenReturn(new AvailableQuestionCount(0));

        DialogResponse response = dialogHandler.handleMessage("p");

        assertEquals(
                "There are no questions available yet. Please try again later.",
                response.message()
        );

        /// Остались в MAIN_MENU: следующая команда трактуется как команда меню
        DialogResponse next = dialogHandler.handleMessage("q");
        assertTrue(next.exitRequested());

        verify(quizBackendClient, never()).startQuiz(anyLong(), anyInt());
    }

    // -------------------- QUESTION COUNT --------------------

    @Test
    @DisplayName("Ввод нечислового значения количества вопросов")
    void handleQuestionCount_nonNumericInput_returnsError() {
        dialogHandler.handleMessage("p");

        DialogResponse response = dialogHandler.handleMessage("abc");

        assertEquals(
                "Please enter a valid whole number.",
                response.message()
        );

        /// Диапазон уже известен из команды p, повторных запросов к backend нет
        verify(quizBackendClient).getQuestionCount();
        verifyNoMoreInteractions(quizBackendClient);
    }

// Переписать после реализации выброса исключения при превышении числа вопросов в базе данных
//
//    @DisplayName("Ввод числа вопросов большего чем в базе вопросов (сейчас -4)")
//    @Test
//    void handleQuestionCount_numberGreaterThanFour_returnsError() {
//        dialogHandler.handleMessage("p");
//
//        DialogResponse response = dialogHandler.handleMessage("5");
//
//        assertEquals(
//                "Please enter a number from 1 to 4.",
//                response.message()
//        );
//
//        verifyNoInteractions(quizBackendClient);
//    }

    @Test
    @DisplayName("Пустой ввод количества вопросов")
    void handleQuestionCount_emptyInput_returnsError() {
        dialogHandler.handleMessage("p");

        DialogResponse response = dialogHandler.handleMessage("");

        assertEquals(
                "Please enter a valid whole number.",
                response.message()
        );

        verify(quizBackendClient).getQuestionCount();
        verifyNoMoreInteractions(quizBackendClient);
    }

    @Test
    @DisplayName("При вводе отрицательного количества запрос передается backend")
    void handleQuestionCount_negativeNumber_callsBackend() {
        dialogHandler.handleMessage("p");

        when(quizBackendClient.startQuiz(TELEGRAM_ID, -1))
                .thenThrow(new BackendApiException(
                        HttpStatus.BAD_REQUEST,
                        "INVALID_ARGUMENT",
                        "Invalid argument"
                ));

        DialogResponse response = dialogHandler.handleMessage("-1");

        assertEquals(
                "The provided data is invalid. Please check your input.",
                response.message()
        );

        verify(quizBackendClient).startQuiz(TELEGRAM_ID, -1);
        verifyNoMoreInteractions(quizBackendClient);
    }

    @Test
    @DisplayName("Ошибка INVALID_ARGUMENT при запуске квиза")
    void handleQuestionCount_invalidArgument_returnsErrorMessage() {
        when(quizBackendClient.startQuiz(TELEGRAM_ID, 2))
                .thenThrow(new BackendApiException(
                        HttpStatus.BAD_REQUEST,
                        "INVALID_ARGUMENT",
                        "Invalid argument"
                ));

        dialogHandler.handleMessage("p");
        DialogResponse response = dialogHandler.handleMessage("2");

        assertEquals(
                "The provided data is invalid. Please check your input.",
                response.message()
        );
        assertFalse(response.exitRequested());

        verify(quizBackendClient).startQuiz(TELEGRAM_ID, 2);
        verify(quizBackendClient, never()).getCurrentQuestion(TELEGRAM_ID);
    }

    @Test
    @DisplayName("Ошибка INVALID_STATE при запуске квиза")
    void handleQuestionCount_invalidState_returnsErrorMessage() {
        when(quizBackendClient.startQuiz(TELEGRAM_ID, 2))
                .thenThrow(new BackendApiException(
                        HttpStatus.CONFLICT,
                        "INVALID_STATE",
                        "Invalid state"
                ));

        dialogHandler.handleMessage("p");
        DialogResponse response = dialogHandler.handleMessage("2");

        assertEquals(
                "This action is not available in the current quiz state.",
                response.message()
        );

        verify(quizBackendClient).startQuiz(TELEGRAM_ID, 2);
        verify(quizBackendClient, never()).getCurrentQuestion(TELEGRAM_ID);
        /// Квиз не стартовал: проверка диапазона отработала на клиенте
        verify(quizBackendClient).getQuestionCount();
        verifyNoMoreInteractions(quizBackendClient);
    }

    @DisplayName("Показывает ошибку, если backend отклонил запуск квиза")
    @Test
    @DisplayName("Недоступность backend при запуске квиза")
    void handleQuestionCount_backendUnavailable_returnsErrorMessage() {
        when(quizBackendClient.startQuiz(TELEGRAM_ID, 2))
                .thenThrow(new BackendUnavailableException(
                        "Backend unavailable",
                        new RuntimeException("Connection refused")
                ));

        dialogHandler.handleMessage("p");
        DialogResponse response = dialogHandler.handleMessage("2");

        assertEquals(
                "The quiz service is temporarily unavailable. Please try again later.",
                response.message()
        );
        assertFalse(response.exitRequested());

        verify(quizBackendClient).startQuiz(TELEGRAM_ID, 2);
        verify(quizBackendClient, never()).getCurrentQuestion(TELEGRAM_ID);
    }

    @Test
    @DisplayName("Неизвестная ошибка backend при запуске квиза")
    void handleQuestionCount_unexpectedApiError_returnsInternalErrorMessage() {
        when(quizBackendClient.startQuiz(TELEGRAM_ID, 2))
                .thenThrow(new BackendApiException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "INTERNAL_ERROR",
                        "Internal server error"
                ));

        dialogHandler.handleMessage("p");
        DialogResponse response = dialogHandler.handleMessage("2");

        assertEquals(
                "An internal error occurred while starting the quiz. Please try again later.",
                response.message()
        );
    }

    @Test
    @DisplayName("Ошибка получения первого вопроса")
    void handleQuestionCount_getCurrentQuestionFails_returnsErrorMessage() {
        when(quizBackendClient.getCurrentQuestion(TELEGRAM_ID))
                .thenThrow(new BackendApiException(
                        HttpStatus.CONFLICT,
                        "INVALID_STATE",
                        "Invalid state"
                ));

        dialogHandler.handleMessage("p");
        DialogResponse response = dialogHandler.handleMessage("2");

        assertEquals(
                "This action is not available in the current quiz state.",
                response.message()
        );

        verify(quizBackendClient).startQuiz(TELEGRAM_ID, 2);
        verify(quizBackendClient).getCurrentQuestion(TELEGRAM_ID);
    }


    @Test
    @DisplayName("Успешный запуск квиза и отображение первого вопроса")
    void handleQuestionCount_validInput_startsQuizAndShowsFirstQuestion() {
        GetCurrentQuestionViewResponse question = createQuestion();

        when(quizBackendClient.getCurrentQuestion(TELEGRAM_ID))
                .thenReturn(question);

        dialogHandler.handleMessage("p");
        DialogResponse response = dialogHandler.handleMessage("2");

        assertTrue(response.message().contains("What is Java?"));
        assertTrue(response.message().contains("1: Programming language"));
        assertTrue(response.message().contains("2: Coffee"));
        assertTrue(response.message().contains("3: Operating system"));
        assertTrue(response.message().contains(
                "Enter the number(s) of your answer."
        ));

        verify(quizBackendClient).startQuiz(TELEGRAM_ID, 2);
        verify(quizBackendClient).getCurrentQuestion(TELEGRAM_ID);
    }

    // -------------------- ANSWERS --------------------

    @Test
    @DisplayName("Ввод нечислового ответа")
    void handleAnswer_nonNumericInput_returnsError() {
        startQuizAndShowQuestion();

        DialogResponse response = dialogHandler.handleMessage("abc");

        assertEquals(
                "Invalid answer. Please enter the answer numbers.",
                response.message()
        );

        verify(quizBackendClient, never())
                .answerQuestion(anyLong(), anyInt(), anySet());
    }

    @Test
    @DisplayName("Номер ответа выходит за допустимый диапазон")
    void handleAnswer_answerOutsideRange_returnsError() {
        startQuizAndShowQuestion();

        DialogResponse response = dialogHandler.handleMessage("4");

        assertEquals(
                "Invalid answer. Please enter the answer numbers.",
                response.message()
        );

        verify(quizBackendClient, never())
                .answerQuestion(anyLong(), anyInt(), anySet());
    }

    @DisplayName("Пустой ввод ответов на вопрос")
    @Test
    void handleAnswer_emptyInput_returnsError() {
        startQuizAndShowQuestion();

        DialogResponse response = dialogHandler.handleMessage("");

        assertEquals(
                "Invalid answer. Please enter the answer numbers.",
                response.message()
        );

        verify(quizBackendClient, never())
                .answerQuestion(anyLong(), anyInt(), anySet());
    }


    @Test
    @DisplayName("Ошибка INVALID_ARGUMENT при отправке ответа")
    void handleAnswer_invalidArgument_returnsErrorMessage() {
        startQuizAndShowQuestion();

        when(quizBackendClient.answerQuestion(
                TELEGRAM_ID, 100, Set.of(0)
        )).thenThrow(new BackendApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_ARGUMENT",
                "Invalid argument"
        ));

        DialogResponse response = dialogHandler.handleMessage("1");

        assertEquals(
                "The provided data is invalid. Please check your input.",
                response.message()
        );
        assertFalse(response.exitRequested());

        verify(quizBackendClient).answerQuestion(
                TELEGRAM_ID, 100, Set.of(0)
        );
    }

    @Test
    @DisplayName("Ошибка INVALID_STATE при отправке ответа")
    void handleAnswer_invalidState_returnsErrorMessage() {
        startQuizAndShowQuestion();

        when(quizBackendClient.answerQuestion(
                TELEGRAM_ID, 100, Set.of(0)
        )).thenThrow(new BackendApiException(
                HttpStatus.CONFLICT,
                "INVALID_STATE",
                "Invalid state"
        ));

        DialogResponse response = dialogHandler.handleMessage("1");

        assertEquals(
                "This action is not available in the current quiz state.",
                response.message()
        );
    }

    @Test
    @DisplayName("Недоступность backend при отправке ответа")
    void handleAnswer_backendUnavailable_returnsErrorMessage() {
        startQuizAndShowQuestion();

        when(quizBackendClient.answerQuestion(
                TELEGRAM_ID, 100, Set.of(0)
        )).thenThrow(new BackendUnavailableException(
                "Backend unavailable",
                new RuntimeException("Connection refused")
        ));

        DialogResponse response = dialogHandler.handleMessage("1");

        assertEquals(
                "The quiz service is temporarily unavailable. Please try again later.",
                response.message()
        );
        assertFalse(response.exitRequested());
    }

    @DisplayName("Вывод при праввильном ответе на вопрос")
    @Test
    void handleAnswer_correctAnswer_showsSuccessAndNextQuestion() {
        GetCurrentQuestionViewResponse firstQuestion = createQuestion();
        GetCurrentQuestionViewResponse secondQuestion =
                new GetCurrentQuestionViewResponse(
                        200L,
                        "What is Python?",
                        List.of("Programming language", "Animal")
                );

        when(quizBackendClient.getCurrentQuestion(TELEGRAM_ID))
                .thenReturn(firstQuestion, secondQuestion);

        AnswerQuestionResponse answerResult =
                new AnswerQuestionResponse(true, List.of(0), 0, false);

        when(quizBackendClient.answerQuestion(
                eq(TELEGRAM_ID),
                eq(100),
                eq(Set.of(0))
        )).thenReturn(answerResult);

        dialogHandler.handleMessage("p");
        dialogHandler.handleMessage("2");

        DialogResponse response = dialogHandler.handleMessage("1");

        assertTrue(response.message().contains(
                "Good job, you answered correctly!"
        ));
        assertTrue(response.message().contains("What is Python?"));

        verify(quizBackendClient).answerQuestion(
                TELEGRAM_ID, 100, Set.of(0)
        );
        verify(quizBackendClient, times(2))
                .getCurrentQuestion(TELEGRAM_ID);
    }

    @DisplayName("Вывод при неправильном ответе на вопрос")
    @Test
    void handleAnswer_incorrectAnswer_showsCorrectAnswersAndNextQuestion() {
        GetCurrentQuestionViewResponse firstQuestion = createQuestion();
        GetCurrentQuestionViewResponse secondQuestion =
                new GetCurrentQuestionViewResponse(
                        200L,
                        "What is Python?",
                        List.of("Programming language", "Animal")
                );

        when(quizBackendClient.getCurrentQuestion(TELEGRAM_ID))
                .thenReturn(firstQuestion, secondQuestion);

        AnswerQuestionResponse answerResult =
                new AnswerQuestionResponse(false, List.of(1), 0, false);

        when(quizBackendClient.answerQuestion(
                eq(TELEGRAM_ID),
                eq(100),
                eq(Set.of(1))
        )).thenReturn(answerResult);

        dialogHandler.handleMessage("p");
        dialogHandler.handleMessage("2");

        DialogResponse response = dialogHandler.handleMessage("2");

        assertTrue(response.message().contains(
                "Incorrect! The correct answers were: 2"
        ));
        assertTrue(response.message().contains("What is Python?"));
    }

    @DisplayName("Правильная обработка ответа из нескольких вариантов")
    @Test
    void handleAnswer_multipleAnswers_areParsedAndSentToBackend() {
        when(quizBackendClient.getCurrentQuestion(TELEGRAM_ID))
                .thenReturn(createQuestion());

        when(quizBackendClient.answerQuestion(
                eq(TELEGRAM_ID),
                eq(100),
                eq(Set.of(0, 1))
        )).thenReturn(
                new AnswerQuestionResponse(true, List.of(0, 1), 0, false)
        );

        // Показываем вопрос
        dialogHandler.handleMessage("p");
        dialogHandler.handleMessage("2");

        // Ответ из двух вариантов
        when(quizBackendClient.getCurrentQuestion(TELEGRAM_ID))
                .thenReturn(createQuestion());

        dialogHandler.handleMessage("1, 2");

        verify(quizBackendClient).answerQuestion(
                TELEGRAM_ID, 100, Set.of(0, 1)
        );
    }

    @DisplayName("Вывод при завершении квиза")
    @Test
    void handleAnswer_finishedQuiz_showsFinalScoreAndReturnsToMenu() {
        when(quizBackendClient.getCurrentQuestion(TELEGRAM_ID))
                .thenReturn(createQuestion());

        when(quizBackendClient.answerQuestion(
                eq(TELEGRAM_ID),
                eq(100),
                eq(Set.of(0))
        )).thenReturn(
                new AnswerQuestionResponse(true, List.of(0), 0, true)
        );

        when(quizBackendClient.finishQuiz(TELEGRAM_ID))
                .thenReturn(new FinishQuizResponse(10, 10, 50));

        dialogHandler.handleMessage("p");
        dialogHandler.handleMessage("2");

        DialogResponse response = dialogHandler.handleMessage("1");

        assertTrue(response.message().contains("Quiz completed!"));
        assertTrue(response.message().contains("Your quiz score: 10"));
        assertTrue(response.message().contains("Your total score: 50"));
        assertTrue(response.message().contains("Choose an action:"));

        verify(quizBackendClient).finishQuiz(TELEGRAM_ID);

        // Проверяем, что после завершения квиза снова доступно главное меню
        DialogResponse menuResponse = dialogHandler.handleMessage("q");

        assertTrue(menuResponse.exitRequested());
        assertEquals("Goodbye!", menuResponse.message());
    }

    @Test
    @DisplayName("Ошибка INVALID_STATE при завершении квиза")
    void handleAnswer_finishQuizInvalidState_returnsErrorMessage() {
        when(quizBackendClient.getCurrentQuestion(TELEGRAM_ID))
                .thenReturn(createQuestion());

        when(quizBackendClient.answerQuestion(
                eq(TELEGRAM_ID),
                eq(100),
                eq(Set.of(0))
        )).thenReturn(
                new AnswerQuestionResponse(true, List.of(0), 0, true)
        );

        when(quizBackendClient.finishQuiz(TELEGRAM_ID))
                .thenThrow(new BackendApiException(
                        HttpStatus.CONFLICT,
                        "INVALID_STATE",
                        "Invalid state"
                ));

        dialogHandler.handleMessage("p");
        dialogHandler.handleMessage("2");

        DialogResponse response = dialogHandler.handleMessage("1");

        assertEquals(
                "This action is not available in the current quiz state.",
                response.message()
        );
        assertFalse(response.exitRequested());

        verify(quizBackendClient).finishQuiz(TELEGRAM_ID);
    }

    // -------------------- LEADERBOARD --------------------

    @Test
    @DisplayName("Ошибка INVALID_ARGUMENT при получении пустой доски лидеров")
    void showLeaderboard_invalidArgument_returnsErrorMessage() {
        when(quizBackendClient.getLeaderboard(TELEGRAM_ID))
                .thenThrow(new BackendApiException(
                        HttpStatus.BAD_REQUEST,
                        "INVALID_ARGUMENT",
                        "Invalid argument"
                ));

        DialogResponse response = dialogHandler.handleMessage("l");

        assertEquals(
                "The provided data is invalid. Please check your input.",
                response.message()
        );
    }

    @Test
    @DisplayName("Ошибка INVALID_STATE при получении доски лидеров")
    void showLeaderboard_invalidState_returnsErrorMessage() {
        when(quizBackendClient.getLeaderboard(TELEGRAM_ID))
                .thenThrow(new BackendApiException(
                        HttpStatus.CONFLICT,
                        "INVALID_STATE",
                        "Invalid state"
                ));

        DialogResponse response = dialogHandler.handleMessage("l");

        assertEquals(
                "This action is not available in the current quiz state.",
                response.message()
        );
    }

    @Test
    @DisplayName("Недоступность backend при получении доски лидеров")
    void showLeaderboard_backendUnavailable_returnsErrorMessage() {
        when(quizBackendClient.getLeaderboard(TELEGRAM_ID))
                .thenThrow(new BackendUnavailableException(
                        "Backend unavailable",
                        new RuntimeException("Connection refused")
                ));

        DialogResponse response = dialogHandler.handleMessage("l");

        assertEquals(
                "The quiz service is temporarily unavailable. Please try again later.",
                response.message()
        );
    }

    @DisplayName("Вывод доски лидеров: в репозитории есть пользователи")
    @Test
    void showLeaderboard_nonEmptyLeaderboard_showsPlayers() {
        List<LeaderboardResponseEntry> entries = List.of(
                new LeaderboardResponseEntry(1, 100, "Alice"),
                new LeaderboardResponseEntry(2, 80, "Bob" )
        );

        when(quizBackendClient.getLeaderboard(TELEGRAM_ID))
                .thenReturn(new GetLeaderboardResponse(entries));

        DialogResponse response = dialogHandler.handleMessage("l");

        assertTrue(response.message().contains("Alice"));
        assertTrue(response.message().contains("100 points"));
        assertTrue(response.message().contains("Bob"));
        assertTrue(response.message().contains("80 points"));
    }

    // -------------------- TEST HELPERS --------------------

    private GetCurrentQuestionViewResponse createQuestion() {
        return new GetCurrentQuestionViewResponse(
                100L,
                "What is Java?",
                List.of(
                        "Programming language",
                        "Coffee",
                        "Operating system"
                )
        );
    }

    private void startQuizAndShowQuestion() {
        when(quizBackendClient.getCurrentQuestion(TELEGRAM_ID))
                .thenReturn(createQuestion());

        dialogHandler.handleMessage("p");
        dialogHandler.handleMessage("2");
    }
}
