package best_quizbot.presentation.admin_rest_controller;

import best_quizbot.application.admin.AdminAuthenticationException;
import best_quizbot.application.admin.AdminService;
import best_quizbot.application.port.AdminQuestionView;
import best_quizbot.application.port.AdminUserView;
import best_quizbot.domain.Question;
import best_quizbot.domain.User;
import best_quizbot.infrastructure.security.SecurityConfig;
import best_quizbot.presentation.admin_rest_controller.dto.request.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.hibernate.grammars.hql.HqlParser;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminEndPointsController.class)
@Import(SecurityConfig.class)
class AdminEndPointsControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AdminService adminService;

    private final LocalDateTime time = LocalDateTime.now();

    private final String TOKEN = "valid-token";
    private final String AUTH_HEADER = "Bearer " + TOKEN;

    private final long USER_ID = 1L;
    private final long TELEGRAM_ID = 123456789L;
    private final int QUESTION_ID = 1;
    private final String USER_NAME = "@test-user";
    private final String NICKNAME = "test-user";
    private final int SCORE = 100;


    private AdminUserView createAdminView(boolean isReal) {
        User user;
        if (isReal) {
            user = new User(
                    TELEGRAM_ID,
                    USER_NAME,
                    NICKNAME,
                    SCORE,
                    true
            );
        }else {
            user = new User(
                    null,
                    USER_NAME,
                    NICKNAME,
                    SCORE,
                    false
                    );
        }
        return new AdminUserView(USER_ID, user, time);
    }

    private Question createQuestion() {
        return new Question(
                QUESTION_ID,
                "What is Java?",
                List.of("Programming language", "Database", "Operating system"),
                Set.of(0)
        );
    }

    // Пользователи (Users)
    // createFakeUser
    @DisplayName("Должен вернуть 200 при корректном запросе на создание пользователя")
    @Test
    void createFakeUserShouldReturn200WhenRequestIsValid() throws Exception {
        CreateFakeUserRequest request = new CreateFakeUserRequest(USER_NAME, NICKNAME, SCORE);

        mockMvc.perform(post("/admin/users")
                        .header("Authorization", AUTH_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);

        verify(adminService).saveFakeUser(eq(TOKEN), userCaptor.capture());

        User capturedUser = userCaptor.getValue();

        assertEquals(USER_NAME, capturedUser.getUsername());
        assertEquals(NICKNAME, capturedUser.getNickname());
        assertEquals(SCORE, capturedUser.getTotalScore());
    }

    @DisplayName("Должен вернуть 400 при IllegalArgumentException")
    @Test
    void createFakeUserShouldReturn400WhenIllegalArgumentException() throws Exception{
        CreateFakeUserRequest request =
                new CreateFakeUserRequest("", NICKNAME, SCORE);

        mockMvc.perform(post("/admin/users")
                        .header("Authorization", AUTH_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(adminService);
    }

    @DisplayName("Должен вернуть 400 при NullPointerException")
    @Test
    void createFakeUserShouldReturn400WhenNullPointerException() throws Exception{
        CreateFakeUserRequest request =
                new CreateFakeUserRequest(null, null, SCORE);

        mockMvc.perform(post("/admin/users")
                        .header("Authorization", AUTH_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(adminService);
    }

    @DisplayName("Должен вернуть 401 при AdminAuthenticationException")
    @Test
    void createFakeUserShouldReturn401WhenAuthenticationException() throws Exception {
        CreateFakeUserRequest request =
                new CreateFakeUserRequest(USER_NAME, NICKNAME, SCORE);

        doThrow(new AdminAuthenticationException("Invalid token"))
                .when(adminService)
                .saveFakeUser(eq(TOKEN), any(User.class));

        mockMvc.perform(post("/admin/users")
                        .header("Authorization", AUTH_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());

        verify(adminService).saveFakeUser(eq(TOKEN), any(User.class));
    }

    // getUserById
    @DisplayName("Должен вернуть 200 и пользователя, если он существует. Для реальных юзеров")
    @Test
    void getUserByIdShouldReturn200WhenUserExistsReal() throws Exception {
        AdminUserView adminUserView = createAdminView(true);

        when(adminService.getUserById(TOKEN, USER_ID))
                .thenReturn(Optional.of(adminUserView));

        mockMvc.perform(get("/admin/users/{id}", USER_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isOk());

        verify(adminService).getUserById(TOKEN, USER_ID);
    }

    @DisplayName("Должен вернуть 200 и пользователя, если он существует. Для фейковых юзеров")
    @Test
    void getUserByIdShouldReturn200WhenUserExistsFake() throws Exception {
        AdminUserView adminUserView = createAdminView(false);

        when(adminService.getUserById(TOKEN, USER_ID))
                .thenReturn(Optional.of(adminUserView));

        mockMvc.perform(get("/admin/users/{id}", USER_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isOk());

        verify(adminService).getUserById(TOKEN, USER_ID);
    }


    @DisplayName("Должен вернуть 404, если пользователь не существует")
    @Test
    void getUserByIdShouldReturn404WhenUserDoesNotExist()throws Exception{
        when(adminService.getUserById(TOKEN, USER_ID))
                .thenReturn(Optional.empty());

        mockMvc.perform(get("/admin/users/{id}", USER_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isNotFound());

        verify(adminService).getUserById(TOKEN, USER_ID);
    }

    @DisplayName("Должен вернуть 400 при IllegalArgumentException")
    @Test
    void getUserByIdShouldReturn400WhenIllegalArgumentException()throws Exception{
        when(adminService.getUserById(TOKEN, USER_ID))
                .thenThrow(new IllegalArgumentException("Invalid user ID"));

        mockMvc.perform(get("/admin/users/{id}", USER_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isBadRequest());

        verify(adminService).getUserById(TOKEN, USER_ID);
    }

    @DisplayName("Должен вернуть 400 при IllegalStateException")
    @Test
    void getUserByIdShouldReturn400WhenIllegalStateException()throws Exception  {
        doThrow(new IllegalStateException()).when(adminService).getUserById(TOKEN, USER_ID);

        mockMvc.perform(get("/admin/users/{id}", USER_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isBadRequest());

        verify(adminService).getUserById(TOKEN, USER_ID);
    }

    @DisplayName("Должен вернуть 401 при AdminAuthenticationException")
    @Test
    void getUserByIdShouldReturn401WhenAuthenticationException()throws Exception{
        doThrow(AdminAuthenticationException.class).when(adminService).getUserById(TOKEN, USER_ID);

        mockMvc.perform(get("/admin/users/{id}", USER_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isUnauthorized());

        verify(adminService).getUserById(TOKEN, USER_ID);
    }

    @DisplayName("Должен вернуть archivedAt = null для активного пользователя")
    @Test
    void getUserByIdShouldReturnNullArchivedAtForActiveUser() throws Exception{
        User user = new User(TELEGRAM_ID, USER_NAME, NICKNAME, SCORE, true);

        /// Активный пользователь - это archivedAt == null, а не LocalDateTime.from(null)
        when(adminService.getUserById(TOKEN, USER_ID))
                .thenReturn(Optional.of(new AdminUserView(USER_ID, user, null)));

        mockMvc.perform(get("/admin/users/{id}", USER_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(jsonPath("$.userId").value(USER_ID))
                .andExpect(jsonPath("$.archivedAt").value(nullValue()))
                .andExpect(status().isOk());

        verify(adminService).getUserById(TOKEN, USER_ID);
    }

    @DisplayName("Должен вернуть время архивации в archivedAt для архивного пользователя")
    @Test
    void getUserByIdShouldReturnArchivedAtInResponse() throws Exception{
        User user = new User(TELEGRAM_ID, USER_NAME, NICKNAME, SCORE, true);

        when(adminService.getUserById(TOKEN, USER_ID))
                .thenReturn(Optional.of(new AdminUserView(USER_ID, user, time)));

        mockMvc.perform(get("/admin/users/{id}", USER_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(jsonPath("$.userId").value(USER_ID))
                /// Контроллер отдаёт archivedAt строкой, поэтому сравнивать надо с time.toString()
                .andExpect(jsonPath("$.archivedAt").value(time.toString()))
                .andExpect(status().isOk());

        verify(adminService).getUserById(TOKEN, USER_ID);
    }

    //getAllUsers
    @DisplayName("Должен вернуть 200 и список пользователей")
    @Test
    void getAllUsersShouldReturn200WhenUsersExist() throws Exception{
        List<AdminUserView> users = List.of(
                createAdminView(false),
                new AdminUserView(2L, new User(987654321L, "user2", "Test2", 50, true), time)
        );

        when(adminService.getAllUsers(TOKEN)).thenReturn(users);

        mockMvc.perform(get("/admin/users")
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isOk());

        verify(adminService).getAllUsers(TOKEN);
    }

    @DisplayName("Должен вернуть 400 при IllegalArgumentException")
    @Test
    void getAllUsersShouldReturn400WhenIllegalArgumentException()throws Exception{
        when(adminService.getAllUsers(TOKEN))
                .thenThrow(new IllegalArgumentException("Invalid argument"));

        mockMvc.perform(get("/admin/users")
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isBadRequest());

        verify(adminService).getAllUsers(TOKEN);
    }

    @DisplayName("Должен вернуть 400 при IllegalStateException")
    @Test
    void getAllUsersShouldReturn400WhenIllegalStateException()throws Exception{
        when(adminService.getAllUsers(TOKEN))
                .thenThrow(new IllegalStateException("Invalid state"));

        mockMvc.perform(get("/admin/users")
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isBadRequest());

        verify(adminService).getAllUsers(TOKEN);
    }

    @DisplayName("Должен вернуть 401 при AdminAuthenticationException")
    @Test
    void getAllUsersShouldReturn401WhenAuthenticationException()throws Exception{
        when(adminService.getAllUsers(TOKEN))
                .thenThrow(new AdminAuthenticationException("Invalid token"));

        mockMvc.perform(get("/admin/users")
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isUnauthorized());

        verify(adminService).getAllUsers(TOKEN);
    }

    @DisplayName("Должен вернуть 200 при наличии архивированных пользователей")
    @Test
    void getAllUsersShouldIncludeArchivedUsers() throws Exception{
        User user = new User(TELEGRAM_ID, USER_NAME, NICKNAME, SCORE, true);

        /// Список отдаёт и архивных, и активных - админ должен видеть обоих
        when(adminService.getAllUsers(TOKEN)).thenReturn(List.of(
                new AdminUserView(USER_ID, user, time),
                new AdminUserView(2L, user, null)
        ));

        mockMvc.perform(get("/admin/users")
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].archivedAt").value(time.toString()))
                .andExpect(jsonPath("$[1].archivedAt").value(nullValue()));

        verify(adminService).getAllUsers(TOKEN);
    }

    //updateUser
    @DisplayName("Должен вернуть 200 при успешном обновлении пользователя")
    @Test
    void updateUserShouldReturn200WhenUserExists() throws Exception{
        UpdateUserRequest request = new UpdateUserRequest(
                "updated_user",
                "Updated",
                200,
                true
        );

        when(adminService.getUserById(TOKEN, USER_ID))
                .thenReturn(Optional.of(createAdminView(true)));

        mockMvc.perform(put("/admin/users/{id}", USER_ID)
                        .header("Authorization", AUTH_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        ArgumentCaptor<AdminUserView> captor =
                ArgumentCaptor.forClass(AdminUserView.class);

        verify(adminService).getUserById(TOKEN, USER_ID);
        verify(adminService).updateUser(eq(TOKEN), captor.capture());

        AdminUserView updatedView = captor.getValue();

        assertEquals(USER_ID, updatedView.id());
        assertEquals(TELEGRAM_ID, updatedView.user().telegramId);
        assertEquals("updated_user", updatedView.user().getUsername());
        assertEquals("Updated", updatedView.user().getNickname());
        assertEquals(200, updatedView.user().getTotalScore());
        assertTrue(updatedView.user().isUserAdmin());
    }

    @DisplayName("Должен вернуть 404, если пользователь не существует")
    @Test
    void updateUserShouldReturn404WhenUserDoesNotExist()throws Exception{
        UpdateUserRequest request = new UpdateUserRequest(
                USER_NAME, NICKNAME, SCORE, false
        );

        when(adminService.getUserById(TOKEN, USER_ID))
                .thenReturn(Optional.empty());

        mockMvc.perform(put("/admin/users/{id}", USER_ID)
                        .header("Authorization", AUTH_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());

        verify(adminService).getUserById(TOKEN, USER_ID);
    }


    @DisplayName("Должен вернуть 400 при IllegalArgumentException")
    @Test
    void updateUserShouldReturn400WhenIllegalArgumentException() throws Exception {
        UpdateUserRequest request = new UpdateUserRequest(
                USER_NAME, NICKNAME, SCORE, false
        );

        when(adminService.getUserById(TOKEN, USER_ID))
                .thenThrow(new IllegalArgumentException("Invalid user ID"));

        mockMvc.perform(put("/admin/users/{id}", USER_ID)
                        .header("Authorization", AUTH_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(adminService).getUserById(TOKEN, USER_ID);
    }

    @DisplayName("Должен вернуть 400 при IllegalStateException")
    @Test
    void updateUserShouldReturn400WhenIllegalStateException()throws Exception{
        UpdateUserRequest request = new UpdateUserRequest(
                USER_NAME, NICKNAME, SCORE, false
        );

        when(adminService.getUserById(TOKEN, USER_ID))
                .thenThrow(new IllegalStateException("Invalid user ID"));

        mockMvc.perform(put("/admin/users/{id}", USER_ID)
                        .header("Authorization", AUTH_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(adminService).getUserById(TOKEN, USER_ID);
    }


    @DisplayName("Должен вернуть 401 при AdminAuthenticationException")
    @Test
    void updateUserShouldReturn401WhenAuthenticationException() throws Exception {
        UpdateUserRequest request = new UpdateUserRequest(
                USER_NAME, NICKNAME, SCORE, false
        );

        when(adminService.getUserById(TOKEN, USER_ID))
                .thenReturn(Optional.of(createAdminView(false)));

        doThrow(new AdminAuthenticationException("Invalid token"))
                .when(adminService)
                .updateUser(eq(TOKEN), any(AdminUserView.class));

        mockMvc.perform(put("/admin/users/{id}", USER_ID)
                        .header("Authorization", AUTH_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());

        verify(adminService).getUserById(TOKEN, USER_ID);
        verify(adminService).updateUser(eq(TOKEN), any(AdminUserView.class));
    }


    //deleteUser
    @DisplayName("Должен вернуть 200 при успешном удалении пользователя")
    @Test
    void deleteUserShouldReturn200WhenUserExists() throws Exception {
        mockMvc.perform(delete("/admin/users/{id}", USER_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isOk());

        verify(adminService).archiveUser(TOKEN, USER_ID);
    }

    @DisplayName("Должен вернуть 400, если пользователь не существует")
    @Test
    void deleteUserShouldReturn400WhenUserDoesNotExist() throws Exception{
        doThrow(new IllegalArgumentException("User not found"))
                .when(adminService)
                .archiveUser(TOKEN, USER_ID);

        mockMvc.perform(delete("/admin/users/{id}", USER_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isBadRequest());

        verify(adminService).archiveUser(TOKEN, USER_ID);
    }

    @DisplayName("Должен вернуть 400 при IllegalStateException")
    @Test
    void deleteUserShouldReturn400WhenIllegalStateException()throws Exception{
        doThrow(new IllegalStateException("Cannot delete user"))
                .when(adminService)
                .archiveUser(TOKEN, USER_ID);

        mockMvc.perform(delete("/admin/users/{id}", USER_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isBadRequest());

        verify(adminService).archiveUser(TOKEN, USER_ID);
    }

    @DisplayName("Должен вернуть 401 при AdminAuthenticationException")
    @Test
    void deleteUserShouldReturn401WhenAuthenticationException() throws Exception {
        doThrow(new AdminAuthenticationException("Invalid token"))
                .when(adminService)
                .archiveUser(TOKEN, USER_ID);

        mockMvc.perform(delete("/admin/users/{id}", USER_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isUnauthorized());

        verify(adminService).archiveUser(TOKEN, USER_ID);
    }

    @DisplayName("Должен вернуть 400, если Authorization отсутствует")
    @Test
    void deleteUserShouldReturn400WhenAuthorizationHeaderIsMissing() throws Exception {
        mockMvc.perform(delete("/admin/users/{id}", USER_ID))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(adminService);
    }

    //restoreUser
    @DisplayName("restoreUser должен вернуть 200 при существующем пользователе")
    @Test
    void restoreUserShouldReturn200WhenUserExists() throws Exception{
        mockMvc.perform(post("/admin/users/{id}/restore", USER_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isOk())
                .andExpect(content().string(""));

        verify(adminService).restoreUser(TOKEN, USER_ID);
    }

    @DisplayName("Должен вернуть 400 при несуществующем пользователе")
    @Test
    void restoreUserShouldReturn400WhenUserNotFound() throws Exception{
        doThrow(new IllegalArgumentException("User not found"))
                .when(adminService).restoreUser(TOKEN, USER_ID);

        mockMvc.perform(post("/admin/users/{id}/restore", USER_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isBadRequest());

        verify(adminService).restoreUser(TOKEN, USER_ID);
    }

    @DisplayName("Должен вернуть 401 при AdminAuthenticationException")
    @Test
    void restoreUserShouldReturn401WhenAuthenticationException() throws Exception{
        doThrow(new AdminAuthenticationException("Invalid token"))
                .when(adminService).restoreUser(TOKEN, USER_ID);

        mockMvc.perform(post("/admin/users/{id}/restore", USER_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isUnauthorized());

        verify(adminService).restoreUser(TOKEN, USER_ID);
    }

    @DisplayName("Должен вернуть 400 при IllegalStateException")
    @Test
    void restoreUserShouldReturn400WhenIllegalStateException() throws Exception{
        doThrow(new IllegalStateException("Invalid token"))
                .when(adminService).restoreUser(TOKEN, USER_ID);

        mockMvc.perform(post("/admin/users/{id}/restore", USER_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isBadRequest());

        verify(adminService).restoreUser(TOKEN, USER_ID);
    }


    //Вопросы
    //createQuestion
    @DisplayName("Должен вернуть 200 при корректном запросе на создание вопроса")
    @Test
    void createQuestionShouldReturn200WhenRequestIsValid() throws Exception {
        QuestionRequest request = new QuestionRequest(
                "Какой язык используется в JVM?",
                List.of("Java", "Python", "C++"),
                Set.of(0)
        );

        mockMvc.perform(post("/admin/questions")
                        .header("Authorization", AUTH_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        ArgumentCaptor<Question> questionCaptor =
                ArgumentCaptor.forClass(Question.class);

        verify(adminService).createQuestion(eq(TOKEN), questionCaptor.capture());

        Question capturedQuestion = questionCaptor.getValue();

        assertEquals(1, capturedQuestion.id());
        assertEquals(request.text(), capturedQuestion.text());
        assertEquals(request.answers(), capturedQuestion.answers());
        assertEquals(request.correctAnswerIndexes(),
                capturedQuestion.correctAnswerIndexes());
    }

    @DisplayName("Должен вернуть 400 при IllegalArgumentException")
    @Test
    void createQuestionShouldReturn400WhenIllegalArgumentException() throws Exception {
        QuestionRequest request = new QuestionRequest(
                "",
                List.of("Java", "Python"),
                Set.of(0)
        );

        mockMvc.perform(post("/admin/questions")
                        .header("Authorization", AUTH_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(adminService);
    }


    @DisplayName("Должен вернуть 400 при IllegalArgumentException из сервиса")
    @Test
    void createQuestionShouldReturn400WhenServiceThrowsIllegalArgumentException() throws Exception {
        QuestionRequest request = new QuestionRequest(
                "Какой язык используется в JVM?",
                List.of("Java", "Python"),
                Set.of(0)
        );

        doThrow(new IllegalArgumentException("Invalid question"))
                .when(adminService)
                .createQuestion(eq(TOKEN), any(Question.class));

        mockMvc.perform(post("/admin/questions")
                        .header("Authorization", AUTH_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(adminService).createQuestion(eq(TOKEN), any(Question.class));
    }


    @DisplayName("Должен вернуть 400 при IllegalStateException")
    @Test
    void createQuestionShouldReturn400WhenIllegalStateException() throws Exception {
        QuestionRequest request = new QuestionRequest(
                "Какой язык используется в JVM?",
                List.of("Java", "Python"),
                Set.of(0)
        );

        doThrow(new IllegalStateException("Cannot create question"))
                .when(adminService)
                .createQuestion(eq(TOKEN), any(Question.class));

        mockMvc.perform(post("/admin/questions")
                        .header("Authorization", AUTH_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(adminService).createQuestion(eq(TOKEN), any(Question.class));
    }

    @DisplayName("Должен вернуть 401 при AdminAuthenticationException")
    @Test
    void createQuestionShouldReturn401WhenAuthenticationException() throws Exception {
        QuestionRequest request = new QuestionRequest(
                "Какой язык используется в JVM?",
                List.of("Java", "Python"),
                Set.of(0)
        );

        doThrow(new AdminAuthenticationException("Invalid token"))
                .when(adminService)
                .createQuestion(eq(TOKEN), any(Question.class));

        mockMvc.perform(post("/admin/questions")
                        .header("Authorization", AUTH_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());

        verify(adminService).createQuestion(eq(TOKEN), any(Question.class));
    }


    //updateQuestion
    @DisplayName("Должен вернуть 200 при успешном обновлении вопроса")
    @Test
    void updateQuestionShouldReturn200WhenRequestIsValid() throws Exception {
        QuestionRequest request = new QuestionRequest(
                "Обновлённый вопрос?",
                List.of("Java", "Python", "C++"),
                Set.of(0, 2)
        );

        mockMvc.perform(put("/admin/questions/{id}", QUESTION_ID)
                        .header("Authorization", AUTH_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        ArgumentCaptor<Question> questionCaptor =
                ArgumentCaptor.forClass(Question.class);

        verify(adminService).updateQuestion(eq(TOKEN), questionCaptor.capture());

        Question capturedQuestion = questionCaptor.getValue();

        assertEquals(QUESTION_ID, capturedQuestion.id());
        assertEquals(request.text(), capturedQuestion.text());
        assertEquals(request.answers(), capturedQuestion.answers());
        assertEquals(request.correctAnswerIndexes(),
                capturedQuestion.correctAnswerIndexes());
    }


    @DisplayName("Должен вернуть 400 при IllegalArgumentException")
    @Test
    void updateQuestionShouldReturn400WhenIllegalArgumentException()throws Exception{
        QuestionRequest request = new QuestionRequest(
                "",
                List.of("Java", "Python"),
                Set.of(0)
        );

        mockMvc.perform(put("/admin/questions/{id}", QUESTION_ID)
                        .header("Authorization", AUTH_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(adminService);
    }

    @DisplayName("Должен вернуть 400 при IllegalArgumentException из сервиса")
    @Test
    void updateQuestionShouldReturn400WhenServiceThrowsIllegalArgumentException() throws Exception {
        QuestionRequest request = new QuestionRequest(
                "Обновлённый вопрос?",
                List.of("Java", "Python"),
                Set.of(0)
        );

        doThrow(new IllegalArgumentException("Invalid question ID"))
                .when(adminService)
                .updateQuestion(eq(TOKEN), any(Question.class));

        mockMvc.perform(put("/admin/questions/{id}", QUESTION_ID)
                        .header("Authorization", AUTH_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(adminService).updateQuestion(eq(TOKEN), any(Question.class));
    }

    @DisplayName("Должен вернуть 400 при IllegalStateException")
    @Test
    void updateQuestionShouldReturn400WhenIllegalStateException()throws Exception{
        QuestionRequest request = new QuestionRequest(
                "Обновлённый вопрос?",
                List.of("Java", "Python"),
                Set.of(0)
        );

        doThrow(new IllegalStateException("Cannot update question"))
                .when(adminService)
                .updateQuestion(eq(TOKEN), any(Question.class));

        mockMvc.perform(put("/admin/questions/{id}", QUESTION_ID)
                        .header("Authorization", AUTH_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(adminService).updateQuestion(eq(TOKEN), any(Question.class));
    }


    @DisplayName("Должен вернуть 401 при AdminAuthenticationException")
    @Test
    void updateQuestionShouldReturn401WhenAuthenticationException()throws Exception{
        QuestionRequest request = new QuestionRequest(
                "Обновлённый вопрос?",
                List.of("Java", "Python"),
                Set.of(0)
        );

        doThrow(new AdminAuthenticationException("Invalid token"))
                .when(adminService)
                .updateQuestion(eq(TOKEN), any(Question.class));

        mockMvc.perform(put("/admin/questions/{id}", QUESTION_ID)
                        .header("Authorization", AUTH_HEADER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());

        verify(adminService).updateQuestion(eq(TOKEN), any(Question.class));
    }

    //deleteQuestion
    @DisplayName("Должен вернуть 200 при успешном удалении вопроса")
    @Test
    void deleteQuestionShouldReturn200WhenQuestionExists()throws Exception{
        mockMvc.perform(delete("/admin/questions/{id}", QUESTION_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isOk());

        verify(adminService).archiveQuestion(TOKEN, QUESTION_ID);
    }


    @DisplayName("Должен вернуть 400 при если вопрос не найден")
    @Test
    void deleteQuestion_shouldReturn400_whenQuestionNotFound() throws Exception {
        doThrow(new IllegalArgumentException("Question not found"))
                .when(adminService).archiveQuestion(TOKEN, QUESTION_ID);

        mockMvc.perform(delete("/admin/questions/{id}", QUESTION_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isBadRequest());

        verify(adminService).archiveQuestion(TOKEN, QUESTION_ID);
    }

    @DisplayName("Должен вернуть 400 при IllegalStateException")
    @Test
    void deleteQuestionShouldReturn400WhenIllegalStateException()throws Exception{
        doThrow(new IllegalStateException("Cannot delete question"))
                .when(adminService).archiveQuestion(TOKEN, QUESTION_ID);

        mockMvc.perform(delete("/admin/questions/{id}", QUESTION_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isBadRequest());

        verify(adminService).archiveQuestion(TOKEN, QUESTION_ID);
    }

    @DisplayName("Должен вернуть 401 при AdminAuthenticationException")
    @Test
    void deleteQuestionShouldReturn401WhenAuthenticationException()throws Exception{
        doThrow(new AdminAuthenticationException("Unauthorized"))
                .when(adminService).archiveQuestion(TOKEN, QUESTION_ID);

        mockMvc.perform(delete("/admin/questions/{id}", QUESTION_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isUnauthorized());

        verify(adminService).archiveQuestion(TOKEN, QUESTION_ID);
    }


    //getQuestion
    @DisplayName("Должен вернуть 200 и вопрос, если он существует")
    @Test
    void getQuestionShouldReturn200WhenQuestionExists()throws Exception{
        Question question = createQuestion();

        when(adminService.getQuestion(TOKEN, QUESTION_ID))
                .thenReturn(new AdminQuestionView(question, time));

        mockMvc.perform(get("/admin/questions/{id}", QUESTION_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isOk());

        verify(adminService).getQuestion(TOKEN, QUESTION_ID);
    }

    @DisplayName("Должен вернуть 400 при IllegalArgumentException")
    @Test
    void getQuestionShouldReturn400WhenIllegalArgumentException()throws Exception{
        doThrow(new IllegalArgumentException("Invalid question id"))
                .when(adminService).getQuestion(TOKEN, QUESTION_ID);

        mockMvc.perform(get("/admin/questions/{id}", QUESTION_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isBadRequest());

        verify(adminService).getQuestion(TOKEN, QUESTION_ID);
    }

    @DisplayName("Должен вернуть 400 при IllegalStateException")
    @Test
    void getQuestionShouldReturn400WhenIllegalStateException()throws Exception{
        doThrow(new IllegalStateException("Invalid question id"))
                .when(adminService).getQuestion(TOKEN, QUESTION_ID);

        mockMvc.perform(get("/admin/questions/{id}", QUESTION_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isBadRequest());

        verify(adminService).getQuestion(TOKEN, QUESTION_ID);
    }

    @DisplayName("Должен вернуть 401 при AdminAuthenticationException")
    @Test
    void getQuestionShouldReturn401WhenAuthenticationException()throws Exception{
        doThrow(new AdminAuthenticationException("Invalid token"))
                .when(adminService).getQuestion(TOKEN, QUESTION_ID);

        mockMvc.perform(get("/admin/questions/{id}", QUESTION_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isUnauthorized());

        verify(adminService).getQuestion(TOKEN, QUESTION_ID);
    }


    //getAllQuestions
    @DisplayName("Должен вернуть 200 и список вопросов")
    @Test
    void getAllQuestionsShouldReturn200WhenQuestionsExist()throws Exception{
        List<AdminQuestionView> questions = List.of(
                new AdminQuestionView (new Question(1, "Question 1", List.of("A", "B"), Set.of(0)), time),
                new AdminQuestionView (new Question(2, "Question 2", List.of("C", "D"), Set.of(1)), time)
        );

        when(adminService.getAllQuestions(TOKEN)).thenReturn(questions);

        mockMvc.perform(get("/admin/questions")
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].text").value("Question 1"))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].text").value("Question 2"));

        verify(adminService).getAllQuestions(TOKEN);
    }

    @DisplayName("Должен вернуть 400 при IllegalArgumentException")
    @Test
    void getAllQuestionsShouldReturn400WhenIllegalArgumentException()throws Exception{
        doThrow(new IllegalArgumentException("Invalid token"))
                .when(adminService).getAllQuestions(TOKEN);

        mockMvc.perform(get("/admin/questions")
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isBadRequest());

        verify(adminService).getAllQuestions(TOKEN);
    }

    @DisplayName("Должен вернуть 400 при IllegalStateException")
    @Test
    void getAllQuestionsShouldReturn400WhenIllegalStateException()throws Exception{
        doThrow(new IllegalStateException("Invalid token"))
                .when(adminService).getAllQuestions(TOKEN);

        mockMvc.perform(get("/admin/questions")
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isBadRequest());

        verify(adminService).getAllQuestions(TOKEN);
    }

    @DisplayName("Должен вернуть 401 при AdminAuthenticationException")
    @Test
    void getAllQuestionsShouldReturn401WhenAuthenticationException()throws Exception{
        when(adminService.getAllQuestions(TOKEN))
                .thenThrow(new AdminAuthenticationException("Unauthorized"));

        mockMvc.perform(get("/admin/questions")
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isUnauthorized());

        verify(adminService).getAllQuestions(TOKEN);
    }


    @DisplayName("restoreQuestion должен вернуть 200 при существующем вопросе")
    @Test
    void restoreQuestionShouldReturn200WhenQuestionExists()throws Exception{
        mockMvc.perform(post("/admin/questions/{id}/restore", QUESTION_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isOk())
                .andExpect(content().string(""));

        verify(adminService).restoreQuestion(TOKEN, QUESTION_ID);
    }


    @DisplayName("Должен вернуть 400 при несуществующем вопросе")
    @Test
    void restoreQuestionShouldReturn400WhenQuestionNotFound()throws Exception{
        doThrow(new IllegalArgumentException("Invalid token"))
                .when(adminService).restoreQuestion(TOKEN, QUESTION_ID);

        mockMvc.perform(post("/admin/questions/{id}/restore", QUESTION_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isBadRequest());

        verify(adminService).restoreQuestion(TOKEN, QUESTION_ID);
    }


    @DisplayName("Должен вернуть 401 при AuthenticationException")
    @Test
    void restoreQuestionShouldReturn401WhenAuthenticationException()throws Exception{
        doThrow(new AdminAuthenticationException("Unauthorized"))
                .when(adminService).restoreQuestion(TOKEN, QUESTION_ID);

        mockMvc.perform(post("/admin/questions/{id}/restore", QUESTION_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isUnauthorized());

        verify(adminService).restoreQuestion(TOKEN, QUESTION_ID);
    }


    @DisplayName("Должен вернуть 400 при IllegalStateException")
    @Test
    void restoreQuestionShouldReturn400WhenIllegalStateException()throws Exception{
        doThrow(new IllegalStateException("Invalid token"))
                .when(adminService).restoreQuestion(TOKEN, QUESTION_ID);

        mockMvc.perform(post("/admin/questions/{id}/restore", QUESTION_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isBadRequest());

        verify(adminService).restoreQuestion(TOKEN, QUESTION_ID);
    }


    @DisplayName("Должен вернуть archivedAt = null для активного вопроса")
    @Test
    void getQuestionShouldReturnNullArchivedAtForActiveQuestion()throws Exception{
        Question question = createQuestion();

        /// Активный вопрос - это archivedAt == null, а не LocalDateTime.from(null)
        when(adminService.getQuestion(TOKEN, QUESTION_ID))
                .thenReturn(new AdminQuestionView(question, null));

        mockMvc.perform(get("/admin/questions/{id}", QUESTION_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(jsonPath("$.id").value(QUESTION_ID))
                .andExpect(jsonPath("$.archivedAt").value(nullValue()))
                .andExpect(status().isOk());

        verify(adminService).getQuestion(TOKEN, QUESTION_ID);
    }

    @DisplayName("Должен вернуть время архивации в archivedAt для архивного вопроса")
    @Test
    void getQuestionShouldReturnArchivedAtInResponse()throws Exception{
        Question question = createQuestion();

        when(adminService.getQuestion(TOKEN, QUESTION_ID))
                .thenReturn(new AdminQuestionView(question, time));

        mockMvc.perform(get("/admin/questions/{id}", QUESTION_ID)
                        .header("Authorization", AUTH_HEADER))
                .andExpect(jsonPath("$.id").value(QUESTION_ID))
                /// Контроллер отдаёт archivedAt строкой, поэтому сравнивать надо с time.toString()
                .andExpect(jsonPath("$.archivedAt").value(time.toString()))
                .andExpect(status().isOk());

        verify(adminService).getQuestion(TOKEN, QUESTION_ID);
    }


    @DisplayName("Должен вернуть 200 при наличии архивированных вопросов")
    @Test
    void getAllQuestionsShouldIncludeArchivedQuestions()throws Exception{
        Question question = createQuestion();

        /// Список отдаёт и архивные, и активные - админ должен видеть оба вида
        when(adminService.getAllQuestions(TOKEN)).thenReturn(List.of(
                new AdminQuestionView(question, time),
                new AdminQuestionView(question, null)
        ));

        mockMvc.perform(get("/admin/questions")
                        .header("Authorization", AUTH_HEADER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].archivedAt").value(time.toString()))
                .andExpect(jsonPath("$[1].archivedAt").value(nullValue()));

        verify(adminService).getAllQuestions(TOKEN);
    }

}