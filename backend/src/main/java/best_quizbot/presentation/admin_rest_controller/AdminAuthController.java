package best_quizbot.presentation.admin_rest_controller;

import best_quizbot.application.admin.AdminAuthenticationException;
import best_quizbot.application.admin.AdminService;
import best_quizbot.presentation.admin_rest_controller.dto.request.AdminLoginRequest;
import best_quizbot.presentation.admin_rest_controller.dto.response.AdminLoginResponse;
import best_quizbot.presentation.admin_rest_controller.dto.response.ErrorResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/auth")
public class AdminAuthController {

    private final AdminService adminService;

    @Autowired
    public AdminAuthController(AdminService adminService) {
        this.adminService = adminService;
    }

    /** /admin/auth/login - POST запрос
     *
     * @param attempt - AdminLoginRequest {"telegramId": 12345, "password": "..."}
     * @return response - ResponseEntity<AdminLoginResponse> {"token": "..."}
     *     клиент обязан слать этот токен в заголовке Authorization: Bearer <token>
     *     во всех последующих запросах к /admin/**
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AdminLoginRequest attempt) {
        String token;
        try {
            token = adminService.login(attempt.telegramId(), attempt.password());
        } catch (AdminAuthenticationException e) {
            /// Специально дженерик-сообщение, не e.getMessage(): "неверный telegramId"
            /// и "неверный пароль" не должны различаться в ответе - иначе можно перебором
            /// узнать, какие telegramId вообще существуют как админы.
            return ResponseEntity.status(401).body(new ErrorResponse("Invalid telegramId or password"));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        }
        return ResponseEntity.ok(new AdminLoginResponse(token));
    }

    /** /admin/auth/logout - POST запрос
     *
     * @param authorization - заголовок "Authorization: Bearer <token>"
     * @return response - ResponseEntity<Void>, 200 всегда (logout идемпотентен)
     */
    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestHeader("Authorization") String authorization) {
        String token;
        try {
            token = AdminAuthHeader.extractToken(authorization);
        } catch (AdminAuthenticationException e) {
            /// тут не логин - просто кривой заголовок, enumeration-риска нет
            return ResponseEntity.status(401).body(new ErrorResponse(e.getMessage()));
        }
        adminService.logout(token);
        return ResponseEntity.ok().build();
    }
}