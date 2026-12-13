package best_quizbot.presentation.admin_rest_controller;

import best_quizbot.application.admin.AdminAuthenticationException;
import best_quizbot.application.admin.AdminService;
import best_quizbot.infrastructure.security.SecurityConfig;
import best_quizbot.presentation.admin_rest_controller.dto.request.AdminLoginRequest;
import best_quizbot.presentation.admin_rest_controller.dto.request.SetPasswordRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminAuthController.class)
@Import(SecurityConfig.class)
class AdminAuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AdminService adminService;

    private final long TG_ID = 12345L;
    private final String PSWD = "password";
    private final String TOKEN = "valid-token";

    @Test
    @DisplayName("Должен вернуть 200 при успешной аутентификации")
    void loginShouldReturn200WhenAdminIsAuthenticated() throws Exception {
        AdminLoginRequest request = new AdminLoginRequest(TG_ID, PSWD);

        when(adminService.login(TG_ID, PSWD)).thenReturn(TOKEN);

        mockMvc.perform(post("/admin/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value(TOKEN));

        verify(adminService).login(TG_ID, PSWD);
    }

    @DisplayName("Должен вернуть 401 при неверных учётных данных")
    @Test
    void loginShouldReturn401WhenAdminIsNotAuthenticated() throws Exception {
        AdminLoginRequest request = new AdminLoginRequest(TG_ID, PSWD);

        when(adminService.login(TG_ID, PSWD)).thenThrow(AdminAuthenticationException.class);

        mockMvc.perform(post("/admin/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());

        verify(adminService).login(TG_ID, PSWD);
    }

    @DisplayName("Должен вернуть 400 при IllegalArgumentException")
    @Test
    void loginShouldReturn400WhenIllegalArgumentException() throws Exception {
        AdminLoginRequest request = new AdminLoginRequest(TG_ID, PSWD);

        when(adminService.login(TG_ID, PSWD)).thenThrow(IllegalArgumentException.class);

        mockMvc.perform(post("/admin/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(adminService).login(TG_ID, PSWD);
    }

    @DisplayName("Должен вернуть 400 при IllegalStateException")
    @Test
    void loginShouldReturn400WhenIllegalStateException() throws Exception {
        AdminLoginRequest request = new AdminLoginRequest(TG_ID, PSWD);

        when(adminService.login(TG_ID, PSWD)).thenThrow(IllegalStateException.class);

        mockMvc.perform(post("/admin/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(adminService).login(TG_ID, PSWD);
    }


    //logout
    @DisplayName("Должен вернуть 200 при успешном logout")
    @Test
    void logoutShouldReturn200WhenLogout() throws Exception {
        mockMvc.perform(post("/admin/auth/logout")
                        .with(csrf())
                        .header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isOk());

        verify(adminService).logout(TOKEN);
    }

    @DisplayName("Должен вернуть 401 при некорректном заголовке Authorization")
    @Test
    void logoutShouldReturn401WhenAuthorizationHeaderIsMalformed() throws Exception {
        mockMvc.perform(post("/admin/auth/logout")
                        .with(csrf())
                        .header("Authorization", TOKEN))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(adminService);
    }

    //setPassword
    @DisplayName("Должен вернуть 200 при успешном setPassword")
    @Test
    void setPasswordShouldReturn200WhenSetPassword() throws Exception {
        mockMvc.perform(post("/admin/auth/set-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SetPasswordRequest(TG_ID, PSWD))))
                .andExpect(status().isOk());
        verify(adminService).setInitialPassword(TG_ID, PSWD);
    }

    @DisplayName("Должен вернуть 401 при AdminAuthenticationException")
    @Test
    void setPasswordShouldReturn401WhenAdminAuthenticationException() throws Exception {
        doThrow(new AdminAuthenticationException("Invalid credentials")).when(adminService).setInitialPassword(TG_ID, PSWD);

        mockMvc.perform(post("/admin/auth/set-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SetPasswordRequest(TG_ID, PSWD))))
                .andExpect(status().isUnauthorized());
        verify(adminService).setInitialPassword(TG_ID, PSWD);
    }

    @DisplayName("Должен вернуть 400 при IllegalArgumentException")
    @Test
    void setPasswordShouldReturn400WhenIllegalArgumentException() throws Exception {
        doThrow(new IllegalArgumentException("Invalid argument")).when(adminService).setInitialPassword(TG_ID, PSWD);

        mockMvc.perform(post("/admin/auth/set-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SetPasswordRequest(TG_ID, PSWD))))
                .andExpect(status().isBadRequest());
        verify(adminService).setInitialPassword(TG_ID, PSWD);
    }

    @DisplayName("Должен вернуть 400 при IllegalStateException")
    @Test
    void setPasswordShouldReturn400WhenIllegalStateException() throws Exception {
        doThrow(new IllegalStateException("Invalid state")).when(adminService).setInitialPassword(TG_ID, PSWD);

        mockMvc.perform(post("/admin/auth/set-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SetPasswordRequest(TG_ID, PSWD))))
                .andExpect(status().isBadRequest());
        verify(adminService).setInitialPassword(TG_ID, PSWD);
    }


}