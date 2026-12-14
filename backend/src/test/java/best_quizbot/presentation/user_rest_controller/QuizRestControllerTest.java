package best_quizbot.presentation.user_rest_controller;

import best_quizbot.application.FakeQuestionRepo;
import best_quizbot.application.FakeQuizRepo;
import best_quizbot.application.FakeUserRepo;

import best_quizbot.presentation.user_rest_controller.GlobalExceptionHandler;
import best_quizbot.presentation.user_rest_controller.QuizRestController;
import best_quizbot.presentation.user_rest_controller.dto.request.AbortQuizRequest;
import best_quizbot.presentation.user_rest_controller.dto.request.AnswerQuestionRequest;
import best_quizbot.presentation.user_rest_controller.dto.request.FinishQuizRequest;
import best_quizbot.presentation.user_rest_controller.dto.request.StartQuizRequest;
import best_quizbot.presentation.user_rest_controller.dto.response.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import best_quizbot.domain.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;


import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


class QuizRestControllerTest {


    private FakeUserRepo userRepo;
    private FakeQuestionRepo questionRepo;
    private FakeQuizRepo quizRepo;
    private Clock clock;
    private QuizRestController controller;
    private MockMvc mockMvc;
    private ObjectMapper objectMapper;



    @BeforeEach
    void setUp() {
        userRepo = new FakeUserRepo();
        questionRepo = new FakeQuestionRepo();
        quizRepo = new FakeQuizRepo();
        clock = Clock.fixed(Instant.parse("2026-11-08T12:00:00Z"), ZoneId.of("UTC"));

        userRepo.saveUserInfo(new User(12345L, "@Alice", "Alice", 100));
        userRepo.saveUserInfo(new User(67890L, "@Bob", "Bob", 200));

        controller = new QuizRestController(questionRepo, quizRepo, userRepo, clock);

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        objectMapper = new ObjectMapper().findAndRegisterModules();
    }

    // ---------------- START ----------------

    @Test
    @DisplayName("POST /api/start successfully creates new quiz session")
    void startQuizMockMvc() throws Exception {
        StartQuizRequest request = new StartQuizRequest(12345, 2);

        mockMvc.perform(post("/api/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.newQuizCreated").value(true));

    }

//    Этот тест скорее всего нужно будет переписать после реализации выброса ошибки
//    при вводе числа большего, чем есть вопросов в бд
//
//    @Test
//    @DisplayName("POST /api/start with invalid count returns 400 Bad Request")
//    void startQuizInvalidCount() throws Exception {
//        StartQuizRequest request = new StartQuizRequest(12345, 0);
//
//        mockMvc.perform(post("/api/start")
//                        .contentType(MediaType.APPLICATION_JSON)
//                        .content(objectMapper.writeValueAsString(request)))
//                .andDo(print())
//                .andExpect(status().isBadRequest());
//    }

    @Test
    @DisplayName("POST /api/start with negative telegramId returns 400 Bad Request")
    void startQuizNegativeTelegramId() throws Exception {
        StartQuizRequest request = new StartQuizRequest(-5, 2);

        mockMvc.perform(post("/api/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_ARGUMENT"))
                .andExpect(jsonPath("$.message")
                        .value("Некорректные входные данные"));
    }

    @Test
    @DisplayName("POST /api/start with zero questionCount returns 400 Bad Request")
    void startQuizInvalidQuestionCount() throws Exception {

        StartQuizRequest request = new StartQuizRequest(12345, 0);

        mockMvc.perform(post("/api/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_ARGUMENT"));
    }

    // ---------------- ANSWER ----------------

    @Test
    @DisplayName("POST /api/answer successfully records user answer")
    void answerQuestionMockMvc() throws Exception {

        startQuiz();

        AnswerQuestionRequest request = new AnswerQuestionRequest(12345, 1, Set.of(1));

        mockMvc.perform(post("/api/answer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.correct").value(true))
                .andExpect(jsonPath("$.currentScore").isNumber())
                .andExpect(jsonPath("$.finished").value(false));
    }

    @Test
    @DisplayName("POST /api/answer with empty chosen answers returns 400 Bad Request")
    void answerQuestionEmptyChosen() throws Exception {

        startQuiz();

        AnswerQuestionRequest request = new AnswerQuestionRequest(12345, 1, Set.of());

        mockMvc.perform(post("/api/answer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_ARGUMENT"));
    }

    @Test
    @DisplayName("POST /api/answer without active quiz returns 409")
    void answerQuestionWithoutActiveQuiz() throws Exception {

        AnswerQuestionRequest request =
                new AnswerQuestionRequest(12345L, 1, Set.of(1));

        mockMvc.perform(post("/api/answer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATE"));
    }

    // ---------------- FINISH ----------------

    @Test
    @DisplayName("POST /api/finish successfully finishes quiz session")
    void finishQuizMockMvc() throws Exception {

        startQuiz();
        answerQuestion();

        FinishQuizRequest request = new FinishQuizRequest(12345);

        mockMvc.perform(post("/api/finish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.sessionId").isNumber())
                .andExpect(jsonPath("$.quizScore").isNumber())
                .andExpect(jsonPath("$.userTotalScore").isNumber());
    }

    @Test
    @DisplayName("POST /api/finish without active quiz returns 409")
    void finishQuizNoActiveQuiz() throws Exception {

        FinishQuizRequest request = new FinishQuizRequest(12345);

        mockMvc.perform(post("/api/finish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATE"));
    }

    // ---------------- ABORT ----------------

    @Test
    @DisplayName("POST /api/abort successfully aborts quiz")
    void abortQuizMockMvc() throws Exception {

        startQuiz();

        AbortQuizRequest request = new AbortQuizRequest(12345);

        mockMvc.perform(post("/api/abort")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.sessionId").isNumber())
                .andExpect(jsonPath("$.quizScore").isNumber())
                .andExpect(jsonPath("$.userTotalScore").isNumber());
    }

    @Test
    @DisplayName("POST /api/abortwithout active quiz returns 409")
    void abortQuizNoActiveQuiz() throws Exception {

        AbortQuizRequest request = new AbortQuizRequest(12345);

        mockMvc.perform(post("/api/abort")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATE"));
    }

    // ---------------- CURRENT QUESTION ----------------

    @Test
    @DisplayName("GET /api/current_question returns active question view")
    void currentQuestionMockMvc() throws Exception {

        startQuiz();

        mockMvc.perform(get("/api/current_question")
                        .param("telegramId", "12345"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.questionId").value(1))
                .andExpect(jsonPath("$.text").isNotEmpty())
                .andExpect(jsonPath("$.answers").isArray());
    }

    @Test
    @DisplayName("GET /api/current_question without active quiz returns 409")
    void currentQuestionWithoutActiveQuiz() throws Exception {

        mockMvc.perform(get("/api/current_question")
                        .param("telegramId", "12345"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATE"));
    }

    // ---------------- LEADERBOARD ----------------

    @Test
    @DisplayName("GET /api/leaderboard returns leaderboard entries")
    void leaderboardMockMvc() throws Exception {

        mockMvc.perform(get("/api/leaderboard")
                        .param("telegramId", "12345"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.leaderboard").isArray());
    }

    // ---------------- MULTIPLE USERS ----------------

    @Test
    @DisplayName("GET /api/available-question-count returns number of available questions")
    void getAvailableQuestionCountReturn200AndNumberOfQuestions() throws Exception{
        mockMvc.perform(get("/api/question-count"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.availableQuestionCount").value(3));

    }

    @Test
    @DisplayName("Direct method calls on QuizRestController verify correct DTO returns")
    void directControllerInvocations() {
        ResponseEntity<StartQuizResponse> startResponse = controller.start(new StartQuizRequest(12345, 2));
        assertEquals(HttpStatus.OK, startResponse.getStatusCode());
        assertNotNull(startResponse.getBody());
        assertTrue(startResponse.getBody().newQuizCreated());

        ResponseEntity<GetCurrentQuestionViewResponse> questionResponse = controller.presentQuestion(12345);
        assertEquals(HttpStatus.OK, questionResponse.getStatusCode());
        assertNotNull(questionResponse.getBody());
        assertEquals(1, questionResponse.getBody().questionId());

        ResponseEntity<AnswerQuestionResponse> answerResponse = controller.answer(new AnswerQuestionRequest(12345, 1, Set.of(1)));
        assertEquals(HttpStatus.OK, answerResponse.getStatusCode());
        assertNotNull(answerResponse.getBody());
        assertTrue(answerResponse.getBody().correct());

        ResponseEntity<FinishQuizResponse> finishResponse = controller.finish(new FinishQuizRequest(12345));
        assertEquals(HttpStatus.OK, finishResponse.getStatusCode());
        assertNotNull(finishResponse.getBody());

        ResponseEntity<GetLeaderboardResponse> leaderboardResponse = controller.leaderboard(12345);
        assertEquals(HttpStatus.OK, leaderboardResponse.getStatusCode());
        assertNotNull(leaderboardResponse.getBody());
        assertFalse(leaderboardResponse.getBody().leaderboard().isEmpty());
    }

    @Test
    @DisplayName("Multiple users have independent dialogs and quiz sessions")
    void independentUserDialogs() throws Exception {

        startQuiz(12345L, 2);
        startQuiz(67890L, 1);

        mockMvc.perform(get("/api/current_question")
                        .param("telegramId", "12345"))
                .andExpect(status().isOk());

        AnswerQuestionRequest answerB =
                new AnswerQuestionRequest(67890L, 1, Set.of(1));

        mockMvc.perform(post("/api/answer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(answerB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.finished").value(true));

        AnswerQuestionRequest answerA =
                new AnswerQuestionRequest(12345L, 1, Set.of(1));

        mockMvc.perform(post("/api/answer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(answerA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.finished").value(false));
    }

    // ---------------- HELPERS ----------------

    private void startQuiz() throws Exception {
        startQuiz(12345L, 2);
    }

    private void startQuiz(long telegramId, int questionCount)
            throws Exception {

        StartQuizRequest request =
                new StartQuizRequest(telegramId, questionCount);

        mockMvc.perform(post("/api/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    private void answerQuestion() throws Exception {

        AnswerQuestionRequest request =
                new AnswerQuestionRequest(12345L, 1, Set.of(1));

        mockMvc.perform(post("/api/answer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }
}