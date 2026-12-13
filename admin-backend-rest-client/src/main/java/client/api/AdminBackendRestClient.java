
package client.api;

import client.api.dto.request.*;
import client.api.dto.response.*;

import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Set;

public class AdminBackendRestClient implements AdminBackendClient {

    private final RestClient restClient;

    // Current admin session token
    private String token;

    public AdminBackendRestClient(String baseUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    // =====================================================
    // Authentication
    // =====================================================

    /**
     * Clears authentication token
     */
    @Override
    public void clearAuthentication() {
        this.token = null;
    }

    /**
     * POST /admin/auth/login
     * Authenticates an admin and stores the received token.
     */
    @Override
    public void login(long telegramId, String password)
            throws HttpClientErrorException {

        AdminLoginRequest request =
                new AdminLoginRequest(telegramId, password);

        AdminLoginResponse response = restClient.post()
                .uri("/admin/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(AdminLoginResponse.class);

        if (response == null || response.token() == null
                || response.token().isBlank()) {
            throw new IllegalStateException(
                    "Server returned an empty authentication token"
            );
        }

        this.token = response.token();
    }

    /**
     * POST /admin/auth/set-password
     * Sets the initial password. No authentication required.
     */
    @Override
    public void setPassword(long telegramId, String password)
            throws HttpClientErrorException {

        SetPasswordRequest request =
                new SetPasswordRequest(telegramId, password);

        restClient.post()
                .uri("/admin/auth/set-password")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .toBodilessEntity();
    }

    /**
     * POST /admin/auth/logout
     * Invalidates the current session on the backend.
     * @throws HttpClientErrorException when status isn't 200 and IllegalStateException when admin is not logged in
     */
    @Override
    public void logout() throws HttpClientErrorException, IllegalStateException {

        String currentToken = requireToken();

        restClient.post()
                .uri("/admin/auth/logout")
                .header("Authorization", "Bearer " + currentToken)
                .retrieve()
                .toBodilessEntity();

        // Clear local token only after successful logout.
        clearAuthentication();
    }

    /**
     * Checks whether this client currently has a stored token.
     */
    public boolean isAuthenticated() {
        return token != null && !token.isBlank();
    }

    /**
     * Returns the current token or throws an exception.
     */
    private String requireToken() {
        if (!isAuthenticated()) {
            throw new IllegalStateException(
                    "Admin is not authenticated. Please login first."
            );
        }

        return token;
    }

    /**
     * Adds the Authorization header to a request.
     * @throws IllegalStateException when admin is not logged in
     */
    private RestClient.RequestHeadersSpec<?> authorized(
            RestClient.RequestHeadersSpec<?> request) throws IllegalStateException {

        return request.header(
                "Authorization",
                "Bearer " + requireToken()
        );
    }

    // =====================================================
    // CRUD for users
    // =====================================================

    /**
     * POST /admin/users
     * Creates a fake user only.
     */
    @Override
    public void createFakeUser(
            String username,
            String nickname,
            int totalScore
    ) throws HttpClientErrorException, IllegalStateException {

        CreateFakeUserRequest request =
                new CreateFakeUserRequest(
                        username,
                        nickname,
                        totalScore
                );

        authorized(restClient.post()
                .uri("/admin/users")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request))
                .retrieve()
                .toBodilessEntity();
    }

    /**
     * GET /admin/users/{telegramId}
     */
    @Override
    public UserResponse readUser(long telegramId)
            throws HttpClientErrorException, IllegalStateException {

        return authorized(restClient.get()
                .uri("/admin/users/{telegramId}", telegramId))
                .retrieve()
                .body(UserResponse.class);
    }

    /**
     * GET /admin/users
     * Returns all users (real and fake).
     */
    @Override
    public List<UserResponse> readAllUsers()
            throws HttpClientErrorException, IllegalStateException {

        List<UserResponse> response = authorized(restClient.get()
                .uri("/admin/users"))
                .retrieve()
                .body(
                        new org.springframework.core.ParameterizedTypeReference<
                                List<UserResponse>>() {}
                );

        return response;
    }

    /**
     * PUT /admin/users/{telegramId}
     * Completely replaces user data.
     */
    @Override
    public void updateUser(
            long telegramId,
            String username,
            String nickname,
            int totalScore,
            boolean isAdmin,
            boolean isUserReal
    ) throws HttpClientErrorException, IllegalStateException {

        UpdateUserRequest request =
                new UpdateUserRequest(
                        username,
                        nickname,
                        totalScore,
                        isAdmin,
                        isUserReal
                );

        authorized(restClient.put()
                .uri("/admin/users/{telegramId}", telegramId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request))
                .retrieve()
                .toBodilessEntity();
    }

    /**
     * DELETE /admin/users/{telegramId}
     */
    @Override
    public void deleteUser(long telegramId)
            throws HttpClientErrorException, IllegalStateException {

        authorized(restClient.delete()
                .uri("/admin/users/{telegramId}", telegramId))
                .retrieve()
                .toBodilessEntity();
    }

    // =====================================================
    // CRUD for questions
    // =====================================================

    /**
     * POST /admin/questions
     */
    @Override
    public void createQuestion(
            String text,
            List<String> answers,
            Set<Integer> correctAnswerIndexes
    ) throws HttpClientErrorException, IllegalStateException {

        QuestionRequest request =
                new QuestionRequest(
                        text,
                        answers,
                        correctAnswerIndexes
                );

        authorized(restClient.post()
                .uri("/admin/questions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request))
                .retrieve()
                .toBodilessEntity();
    }

    /**
     * GET /admin/questions/{id}
     */
    @Override
    public QuestionResponse readQuestion(long questionId)
            throws HttpClientErrorException, IllegalStateException {

        return authorized(restClient.get()
                .uri("/admin/questions/{id}", questionId))
                .retrieve()
                .body(QuestionResponse.class);
    }

    /**
     * GET /admin/questions
     */
    @Override
    public List<QuestionResponse> readAllQuestions()
            throws HttpClientErrorException, IllegalStateException {

        return authorized(restClient.get()
                .uri("/admin/questions"))
                .retrieve()
                .body(
                        new org.springframework.core.ParameterizedTypeReference<
                                List<QuestionResponse>>() {}
                );
    }

    /**
     * PUT /admin/questions/{id}
     */
    @Override
    public void updateQuestion(
            long questionId,
            String text,
            List<String> answers,
            Set<Integer> correctAnswerIndexes
    ) throws HttpClientErrorException, IllegalStateException {

        QuestionRequest request =
                new QuestionRequest(
                        text,
                        answers,
                        correctAnswerIndexes
                );

        authorized(restClient.put()
                .uri("/admin/questions/{id}", questionId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request))
                .retrieve()
                .toBodilessEntity();
    }

    /**
     * DELETE /admin/questions/{id}
     */
    @Override
    public void deleteQuestion(long questionId)
            throws HttpClientErrorException, IllegalStateException {

        authorized(restClient.delete()
                .uri("/admin/questions/{id}", questionId))
                .retrieve()
                .toBodilessEntity();
    }
}
