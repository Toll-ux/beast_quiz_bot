package best_quizbot.presentation.admin_rest_controller;

import best_quizbot.application.admin.AdminAuthenticationException;
import best_quizbot.application.admin.AdminService;
import best_quizbot.presentation.admin_rest_controller.dto.request.AdminLoginRequest;
import best_quizbot.presentation.admin_rest_controller.dto.request.SetPasswordRequest;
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

    /** @param adminService сервис, которому делегируются login/logout/set-password */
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

    /** /admin/auth/set-password - POST запрос. Установка пароля в первый раз (пока он
     * == null у данного админа). Без заголовка Authorization - сессии ещё нет.
     *
     * @param request - SetPasswordRequest {"telegramId": 12345, "password": "..."}
     * @return response - ResponseEntity<Void>, 200 при успехе
     */
    @PostMapping("/set-password")
    public ResponseEntity<?> setPassword(@RequestBody SetPasswordRequest request) {
        try {
            adminService.setInitialPassword(request.telegramId(), request.password());
        } catch (AdminAuthenticationException e) {
            return ResponseEntity.status(401).body(
                    e.getMessage().contains("stup") ? new ErrorResponse(e.getMessage()) :
                            new ErrorResponse("Cannot set password for this telegramId") );
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        }
        return ResponseEntity.ok().build();
    }
}