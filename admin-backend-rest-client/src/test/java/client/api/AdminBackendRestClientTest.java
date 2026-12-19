package client.api;

import client.api.dto.response.QuestionResponse;
import client.api.dto.response.UserResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.web.client.HttpClientErrorException;

import java.io.IOException;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AdminBackendRestClientTest {

    private MockWebServer server;
    private AdminBackendRestClient client;
    private final ObjectMapper mapper = new ObjectMapper();

    private static final String TOKEN = "test-admin-token";

    @BeforeEach
    void setUp() throws IOException {
        server = new MockWebServer();
        server.start();

        client = new AdminBackendRestClient(
                server.url("/").toString()
        );
    }

    @AfterEach
    void tearDown() throws IOException {
        server.shutdown();
    }

    // Helpers

    private MockResponse jsonResponse(String body) {
        return new MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(body);
    }

    private MockResponse emptyResponse() {
        return new MockResponse()
                .setResponseCode(200);
    }

    private RecordedRequest takeRequest(
            String method,
            String path
    ) throws InterruptedException {

        RecordedRequest request = server.takeRequest();

        assertEquals(method, request.getMethod());
        assertEquals(
                path,
                request.getRequestUrl().encodedPath()
        );

        return request;
    }

    private JsonNode readBody(RecordedRequest request)
            throws IOException {

        return mapper.readTree(
                request.getBody().readUtf8()
        );
    }

    private void authenticate() throws Exception {
        server.enqueue(jsonResponse(
                "{\"token\":\"" + TOKEN + "\"}"
        ));

        client.login(12345L, "password123");

        takeRequest("POST", "/admin/auth/login");
    }

    private void assertAuthorization(RecordedRequest request) {
        assertEquals(
                "Bearer " + TOKEN,
                request.getHeader("Authorization")
        );
    }

    // Авторизация

    @Test
    @DisplayName("Админ не должен быть авторизован по умолчанию")
    void initially_shouldNotBeAuthenticated() {
        assertFalse(client.isAuthenticated());
    }

    @Test
    @DisplayName("login должен отправлять POST запрос и сохранять токен")
    void login_shouldSendPostRequestAndStoreToken()
            throws Exception {

        server.enqueue(jsonResponse(
                "{\"token\":\"" + TOKEN + "\"}"
        ));

        client.login(12345L, "password123");

        assertTrue(client.isAuthenticated());

        RecordedRequest request =
                takeRequest("POST", "/admin/auth/login");

        assertTrue(
                request.getHeader("Content-Type")
                        .contains("application/json")
        );

        JsonNode body = readBody(request);

        assertEquals(
                12345L,
                body.get("telegramId").asLong()
        );

        assertEquals(
                "password123",
                body.get("password").asText()
        );

        assertNull(request.getHeader("Authorization"));
    }

    @Test
    @DisplayName("login должен кидать исключение, когда токен NULL")
    void login_shouldThrowExceptionWhenTokenIsNull() {

        server.enqueue(jsonResponse(
                "{\"token\":null}"
        ));

        assertThrows(
                IllegalStateException.class,
                () -> client.login(12345L, "password")
        );

        assertFalse(client.isAuthenticated());
    }

    @Test
    @DisplayName("login должен кидать исключение, когда токен пустой")
    void login_shouldThrowExceptionWhenTokenIsBlank() {

        server.enqueue(jsonResponse(
                "{\"token\":\"   \"}"
        ));

        assertThrows(
                IllegalStateException.class,
                () -> client.login(12345L, "password")
        );

        assertFalse(client.isAuthenticated());
    }

    @Test
    @DisplayName("login должен кидать исключение, когда ответ пустой")
    void login_shouldThrowExceptionWhenResponseIsEmpty() {

        server.enqueue(emptyResponse());

        assertThrows(
                IllegalStateException.class,
                () -> client.login(12345L, "password")
        );

        assertFalse(client.isAuthenticated());
    }

    @Test
    @DisplayName("login должен прокидывать HttpError")
    void login_shouldPropagateHttpError() {

        server.enqueue(
                new MockResponse().setResponseCode(401)
        );

        assertThrows(
                HttpClientErrorException.Unauthorized.class,
                () -> client.login(12345L, "wrong-password")
        );

        assertFalse(client.isAuthenticated());
    }

    @Test
    @DisplayName("clearAuthentication должен очищать токен")
    void clearAuthentication_shouldRemoveToken()
            throws Exception {

        authenticate();

        assertTrue(client.isAuthenticated());

        client.clearAuthentication();

        assertFalse(client.isAuthenticated());
    }

    @Test
    @DisplayName("logout должен отправлять POST запрос и очищать токен")
    void logout_shouldSendPostRequestAndClearToken()
            throws Exception {

        authenticate();

        server.enqueue(emptyResponse());

        client.logout();

        assertFalse(client.isAuthenticated());

        RecordedRequest request =
                takeRequest("POST", "/admin/auth/logout");

        assertAuthorization(request);
    }

    @Test
    @DisplayName("logout должен кидать исключение, когда юзер не авторизован")
    void logout_shouldThrowExceptionWhenNotAuthenticated() {

        assertThrows(
                IllegalStateException.class,
                () -> client.logout()
        );

        assertEquals(0, server.getRequestCount());
    }

    @Test
    @DisplayName("logout должен сохранять токен при неудачном запросе")
    void logout_shouldPreserveTokenWhenRequestFails()
            throws Exception {

        authenticate();

        server.enqueue(
                new MockResponse().setResponseCode(401)
        );

        assertThrows(
                HttpClientErrorException.Unauthorized.class,
                () -> client.logout()
        );

        assertTrue(client.isAuthenticated());

        RecordedRequest request =
                takeRequest("POST", "/admin/auth/logout");

        assertAuthorization(request);
    }

    // Установка пароля

    @Test
    @DisplayName("setPassword должен отправлять POST запрос")
    void setPassword_shouldSendPostRequest()
            throws Exception {

        server.enqueue(emptyResponse());

        client.setPassword(12345L, "newPassword");

        RecordedRequest request =
                takeRequest(
                        "POST",
                        "/admin/auth/set-password"
                );

        assertTrue(
                request.getHeader("Content-Type")
                        .contains("application/json")
        );

        JsonNode body = readBody(request);

        assertEquals(
                12345L,
                body.get("telegramId").asLong()
        );

        assertEquals(
                "newPassword",
                body.get("password").asText()
        );

        // Setting the initial password does not require login.
        assertNull(request.getHeader("Authorization"));
    }

    @Test
    @DisplayName("setPassword должен прокидывать HttpError")
    void setPassword_shouldPropagateHttpError() {

        server.enqueue(
                new MockResponse().setResponseCode(400)
        );

        assertThrows(
                HttpClientErrorException.BadRequest.class,
                () -> client.setPassword(12345L, "password")
        );
    }


    // CRUD для пользователей (база данных users)

    @Test
    @DisplayName("createFakeUser должен отправлять POST запрос")
    void createFakeUser_shouldSendPostRequest()
            throws Exception {

        authenticate();
        server.enqueue(emptyResponse());

        client.createFakeUser(
                "test_user",
                "Test Nickname",
                100
        );

        RecordedRequest request =
                takeRequest("POST", "/admin/users");

        assertAuthorization(request);

        assertTrue(
                request.getHeader("Content-Type")
                        .contains("application/json")
        );

        JsonNode body = readBody(request);

        assertEquals(
                "test_user",
                body.get("username").asText()
        );

        assertEquals(
                "Test Nickname",
                body.get("nickname").asText()
        );

        assertEquals(
                100,
                body.get("Score").asInt()
        );
    }

    @Test
    @DisplayName("readUser должен отправлять GET запрос")
    void readUser_shouldSendGetRequest()
            throws Exception {

        authenticate();

        server.enqueue(jsonResponse("{}"));

        var response = client.readUser(42L);

        assertNotNull(response);

        RecordedRequest request =
                takeRequest("GET", "/admin/users/42");

        assertAuthorization(request);

        assertEquals(0, request.getBodySize());
    }

    @Test
    @DisplayName("readAllUsers должен отправлять GET запрос")
    void readAllUsers_shouldSendGetRequest()
            throws Exception {

        authenticate();

        server.enqueue(jsonResponse("[{}, {}]"));

        List<?> response = client.readAllUsers();

        assertNotNull(response);
        assertEquals(2, response.size());

        RecordedRequest request =
                takeRequest("GET", "/admin/users");

        assertAuthorization(request);

        assertEquals(0, request.getBodySize());
    }

    @Test
    @DisplayName("updateUser должен отправлять PUT запрос")
    void updateUser_shouldSendPutRequest()
            throws Exception {

        authenticate();
        server.enqueue(emptyResponse());

        client.updateUser(
                42L,
                "updated_user",
                "Updated Nickname",
                250,
                true
        );

        RecordedRequest request =
                takeRequest("PUT", "/admin/users/42");

        assertAuthorization(request);

        assertTrue(
                request.getHeader("Content-Type")
                        .contains("application/json")
        );

        JsonNode body = readBody(request);

        assertEquals(
                "updated_user",
                body.get("username").asText()
        );

        assertEquals(
                "Updated Nickname",
                body.get("nickname").asText()
        );

        assertEquals(
                250,
                body.get("totalScore").asInt()
        );

        assertTrue(body.get("isAdmin").asBoolean());
    }

    @Test
    @DisplayName("archiveUser должен отправлять DELETE запрос")
    void archiveUser_shouldSendDeleteRequest()
            throws Exception {

        authenticate();
        server.enqueue(emptyResponse());

        client.archiveUser(42L);

        RecordedRequest request =
                takeRequest("DELETE", "/admin/users/42");

        assertAuthorization(request);

        assertEquals(0, request.getBodySize());
    }

    @DisplayName("Команда restoreUser отправляет запрос по пути восстановления")
    @Test
    void restoreUserSendsPostToRestorePath() throws Exception{

        authenticate();
        server.enqueue(emptyResponse());

        client.restoreUser(10L);

        RecordedRequest request =
                takeRequest("POST", "/admin/users/10/restore");

        assertAuthorization(request);

        assertEquals(0, request.getBodySize());
    }

    @DisplayName("restoreUser вызывает исключение, если бэкенд возвращает ошибку")
    @Test
    void restoreUserThrowsWhenBackendReturnsError() throws Exception{

        authenticate();

        server.enqueue(
                new MockResponse().setResponseCode(400)
        );

        assertThrows(
                HttpClientErrorException.BadRequest.class,
                () -> client.restoreUser(999L)
        );

        RecordedRequest request =
                takeRequest("POST", "/admin/users/999/restore");

        assertAuthorization(request);
    }

    @DisplayName("restoreUser вызывает исключение, если пользователь не авторизован")
    @Test
    void restoreUserThrowsWhenNotAuthenticated() throws Exception{
        assertThrows(IllegalStateException.class,
                () -> client.restoreUser(1L)
        );
    }

    @DisplayName("readUser десериализует archivedAt")
    @Test
    void readUserDeserializesArchivedAt() throws Exception{

        authenticate();
        server.enqueue(jsonResponse("""
                {
                  "userId": 42,
                  "telegramId": 555,
                  "username": "@user",
                  "nickname": "nick",
                  "totalScore": 10,
                  "isAdmin": false,
                  "isUserReal": true,
                  "archivedAt": "2026-12-16T13:09:30.492795"
                }
                """));

        UserResponse response = client.readUser(42L);

        assertEquals("2026-12-16T13:09:30.492795", response.archivedAt());

        takeRequest("GET", "/admin/users/42");
    }

    @DisplayName("readUser оставляет archivedAt пустым для активного пользователя")
    @Test
    void readUserActiveUserHasNullArchivedAt() throws Exception{

        authenticate();
        server.enqueue(jsonResponse("""
                {
                  "userId": 42,
                  "telegramId": 555,
                  "username": "@user",
                  "nickname": "nick",
                  "totalScore": 10,
                  "isAdmin": false,
                  "isUserReal": true,
                  "archivedAt": null
                }
                """));

        UserResponse response = client.readUser(42L);

        assertNull(response.archivedAt());

        takeRequest("GET", "/admin/users/42");
    }

    // CRUD для вопросов (база данных questions)

    @Test
    @DisplayName("createQuestion должен отправлять POST запрос")
    void createQuestion_shouldSendPostRequest()
            throws Exception {

        authenticate();
        server.enqueue(emptyResponse());

        List<String> answers = List.of(
                "Answer A",
                "Answer B",
                "Answer C"
        );

        Set<Integer> correctIndexes = Set.of(0, 2);

        client.createQuestion(
                "Test question?",
                answers,
                correctIndexes
        );

        RecordedRequest request =
                takeRequest("POST", "/admin/questions");

        assertAuthorization(request);

        assertTrue(
                request.getHeader("Content-Type")
                        .contains("application/json")
        );

        JsonNode body = readBody(request);

        assertEquals(
                "Test question?",
                body.get("text").asText()
        );

        assertEquals(
                answers.size(),
                body.get("answers").size()
        );

        assertEquals(
                "Answer A",
                body.get("answers").get(0).asText()
        );

        assertEquals(
                "Answer B",
                body.get("answers").get(1).asText()
        );

        assertEquals(
                "Answer C",
                body.get("answers").get(2).asText()
        );

        Set<Integer> actualIndexes = new java.util.HashSet<>();

        body.get("correctAnswerIndexes").forEach(
                value -> actualIndexes.add(value.asInt())
        );

        assertEquals(correctIndexes, actualIndexes);
    }

    @Test
    @DisplayName("readQuestion должен отправлять GET запрос")
    void readQuestion_shouldSendGetRequest()
            throws Exception {

        authenticate();

        server.enqueue(jsonResponse("{}"));

        var response = client.readQuestion(10L);

        assertNotNull(response);

        RecordedRequest request =
                takeRequest("GET", "/admin/questions/10");

        assertAuthorization(request);

        assertEquals(0, request.getBodySize());
    }

    @Test
    @DisplayName("readAllQuestions должен отправлять GET запрос")
    void readAllQuestions_shouldSendGetRequest()
            throws Exception {

        authenticate();

        server.enqueue(jsonResponse("[{}, {}]"));

        List<?> response = client.readAllQuestions();

        assertNotNull(response);
        assertEquals(2, response.size());

        RecordedRequest request =
                takeRequest("GET", "/admin/questions");

        assertAuthorization(request);

        assertEquals(0, request.getBodySize());
    }

    @Test
    @DisplayName("updateQuestion должен отправлять PUT запрос")
    void updateQuestion_shouldSendPutRequest()
            throws Exception {

        authenticate();
        server.enqueue(emptyResponse());

        List<String> answers = List.of(
                "First",
                "Second",
                "Third"
        );

        Set<Integer> correctIndexes = Set.of(1);

        client.updateQuestion(
                10L,
                "Updated question?",
                answers,
                correctIndexes
        );

        RecordedRequest request =
                takeRequest("PUT", "/admin/questions/10");

        assertAuthorization(request);

        JsonNode body = readBody(request);

        assertEquals(
                "Updated question?",
                body.get("text").asText()
        );

        assertEquals(
                "First",
                body.get("answers").get(0).asText()
        );

        Set<Integer> actualIndexes = new java.util.HashSet<>();

        body.get("correctAnswerIndexes").forEach(
                value -> actualIndexes.add(value.asInt())
        );

        assertEquals(correctIndexes, actualIndexes);
    }

    @Test
    @DisplayName("deleteQuestion должен отправлять DELETE запрос")
    void deleteQuestion_shouldSendDeleteRequest()
            throws Exception {

        authenticate();
        server.enqueue(emptyResponse());

        client.archiveQuestion(10L);

        RecordedRequest request =
                takeRequest("DELETE", "/admin/questions/10");

        assertAuthorization(request);

        assertEquals(0, request.getBodySize());
    }

    // Защита авторизации

    @Test
    @DisplayName("контроллер должен отказывать на запрос без авторизации")
    void protectedEndpoints_shouldRejectUnauthenticatedRequests() {

        assertThrows(
                IllegalStateException.class,
                () -> client.createFakeUser("user", "Nick", 10)
        );

        assertThrows(
                IllegalStateException.class,
                () -> client.readUser(1L)
        );

        assertThrows(
                IllegalStateException.class,
                () -> client.readAllUsers()
        );

        assertThrows(
                IllegalStateException.class,
                () -> client.updateUser(
                        1L, "user", "Nick", 10, false
                )
        );

        assertThrows(
                IllegalStateException.class,
                () -> client.archiveUser(1L)
        );

        assertThrows(
                IllegalStateException.class,
                () -> client.createQuestion(
                        "Question",
                        List.of("A", "B"),
                        Set.of(0)
                )
        );

        assertThrows(
                IllegalStateException.class,
                () -> client.readQuestion(1L)
        );

        assertThrows(
                IllegalStateException.class,
                () -> client.readAllQuestions()
        );

        assertThrows(
                IllegalStateException.class,
                () -> client.updateQuestion(
                        1L,
                        "Question",
                        List.of("A", "B"),
                        Set.of(0)
                )
        );

        assertThrows(
                IllegalStateException.class,
                () -> client.archiveQuestion(1L)
        );

        // No HTTP requests should have been sent.
        assertEquals(0, server.getRequestCount());
    }

    // ошибки HTTP

    @Test
    @DisplayName("readUser должен прокидывать HttpError")
    void readUser_shouldPropagateHttpError()
            throws Exception {

        authenticate();

        server.enqueue(
                new MockResponse().setResponseCode(404)
        );

        assertThrows(
                HttpClientErrorException.NotFound.class,
                () -> client.readUser(999L)
        );

        RecordedRequest request =
                takeRequest("GET", "/admin/users/999");

        assertAuthorization(request);
    }

    @Test
    @DisplayName("createQuestion должен прокидывать HttpError")
    void createQuestion_shouldPropagateHttpError()
            throws Exception {

        authenticate();

        server.enqueue(
                new MockResponse().setResponseCode(400)
        );

        assertThrows(
                HttpClientErrorException.BadRequest.class,
                () -> client.createQuestion(
                        "Question",
                        List.of("A", "B"),
                        Set.of(0)
                )
        );

        RecordedRequest request =
                takeRequest("POST", "/admin/questions");

        assertAuthorization(request);
    }


    @DisplayName("Команда restore отправляет запрос по пути восстановления ")
    @Test
    void restoreQuestionSendsPostToRestorePath() throws Exception{

        authenticate();
        server.enqueue(emptyResponse());

        client.restoreQuestion(10L);

        RecordedRequest request =
                takeRequest("POST", "/admin/questions/10/restore");

        assertAuthorization(request);

        assertEquals(0, request.getBodySize());
    }

    @DisplayName("restoreQuestion вызывает исключение, если бэкенд возвращает ошибку")
    @Test
    void restoreQuestionThrowsWhenBackendReturnsError () throws Exception{

        authenticate();

        server.enqueue(
                new MockResponse().setResponseCode(400)
        );

        assertThrows(
                HttpClientErrorException.BadRequest.class,
                () -> client.restoreQuestion(999L)
        );

        RecordedRequest request =
                takeRequest("POST", "/admin/questions/999/restore");

        assertAuthorization(request);
    }

    @DisplayName("restoreQuestion вызывает исключение, если пользователь не авторизован")
    @Test
    void restoreQuestionThrowsWhenNotAuthenticated() throws Exception{
        assertThrows(IllegalStateException.class,
                () -> client.restoreQuestion(1L)
        );
    }

    @DisplayName("readQuestion десериализует ArchivedAt")
    @Test
    void readQuestionDeserializesArchivedAt() throws Exception{

        authenticate();
        server.enqueue(jsonResponse("""
                {
                  "id": 10,
                  "text": "What is Java?",
                  "answers": ["Java", "Coffee"],
                  "correctAnswerIndexes": [0],
                  "archivedAt": "2026-12-16T13:09:30.492795"
                }
                """));

        QuestionResponse response = client.readQuestion(10L);

        assertEquals("2026-12-16T13:09:30.492795", response.archivedAt());

        takeRequest("GET", "/admin/questions/10");
    }

    @DisplayName("readQuestion оставляет ArchivedAt пустым для активного вопроса")
    @Test
    void readQuestionActiveQuestionHasNullArchivedAt() throws Exception{

        authenticate();
        server.enqueue(jsonResponse("""
                {
                  "id": 10,
                  "text": "What is Java?",
                  "answers": ["Java", "Coffee"],
                  "correctAnswerIndexes": [0],
                  "archivedAt": null
                }
                """));

        QuestionResponse response = client.readQuestion(10L);

        assertNull(response.archivedAt());

        takeRequest("GET", "/admin/questions/10");
    }
}
