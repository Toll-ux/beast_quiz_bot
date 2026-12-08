package best_quizbot.presentation.admin_rest_controller;

import best_quizbot.application.admin.AdminAuthService;
import best_quizbot.application.admin.AdminAuthenticationException;
import best_quizbot.application.admin.AdminService;
import best_quizbot.application.port.AdminQuestionRepository;
import best_quizbot.application.port.AdminUserRepository;
import best_quizbot.domain.Question;
import best_quizbot.domain.User;
import best_quizbot.presentation.admin_rest_controller.dto.request.CreateFakeUserRequest;
import best_quizbot.presentation.admin_rest_controller.dto.request.QuestionRequest;
import best_quizbot.presentation.admin_rest_controller.dto.request.UpdateUserRequest;
import best_quizbot.presentation.admin_rest_controller.dto.response.ErrorResponse;
import best_quizbot.presentation.admin_rest_controller.dto.response.QuestionResponse;
import best_quizbot.presentation.admin_rest_controller.dto.response.UserResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/admin")
public class AdminEndPointsController {

    private final AdminService adminService;

    /** @param adminService сервис, которому делегируется весь CRUD юзеров/вопросов */
    @Autowired
    AdminEndPointsController(AdminService adminService){
        this.adminService = adminService;
    }

    /** Альтернативный конструктор — собирает AdminService из репозиториев напрямую,
     * без Spring-инжекции (например, для тестов).*/
    public AdminEndPointsController(
            AdminUserRepository adminUserRepository,
            AdminQuestionRepository adminQuestionRepository,
            AdminAuthService adminAuth
    ) {
        this.adminService = new AdminService(
                adminUserRepository,
                adminQuestionRepository,
                adminAuth
        );
    }

    // ---- Users ----

    /** /admin/users - POST запрос. Создаёт фейкового (не-telegram) юзера.
     * @param request - CreateFakeUserRequest {"username": "...", "nickname": "..."}
     */
    @PostMapping("/users")
    public ResponseEntity<?> createFakeUser(
            @RequestHeader("Authorization") String authorization,
            @RequestBody CreateFakeUserRequest request) {
        try {
            String token = AdminAuthHeader.extractToken(authorization);
            User user = new User(null, request.username(), request.nickname(), request.totalScore(), false);
            adminService.saveFakeUser(token, user);
        } catch (AdminAuthenticationException e) {
            return ResponseEntity.status(401).body(new ErrorResponse(e.getMessage()));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        }
        return ResponseEntity.ok().build();
    }

    /** /admin/users/{telegramId} - GET запрос.
     * @return 404, если юзера с таким telegramId нет
     */
    @GetMapping("/users/{telegramId}")
    public ResponseEntity<?> getUserById(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("telegramId") long telegramId) {
        Optional<User> user;
        try {
            String token = AdminAuthHeader.extractToken(authorization);
            user = adminService.getUserById(token, telegramId);
        } catch (AdminAuthenticationException e) {
            return ResponseEntity.status(401).body(new ErrorResponse(e.getMessage()));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        }
        return user.<ResponseEntity<?>>map(u -> ResponseEntity.ok(toResponse(u)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /** /admin/users - GET запрос. Список всех юзеров (реальных и фейковых).*/
    @GetMapping("/users")
    public ResponseEntity<?> getAllUsers(@RequestHeader("Authorization") String authorization) {
        List<User> users;
        try {
            String token = AdminAuthHeader.extractToken(authorization);
            users = adminService.getAllUsers(token);
        } catch (AdminAuthenticationException e) {
            return ResponseEntity.status(401).body(new ErrorResponse(e.getMessage()));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        }
        return ResponseEntity.ok(users.stream().map(this::toResponse).toList());
    }

    /** /admin/users/{telegramId} - PUT запрос. Полная замена данных юзера
     * (включая роль admin/normal и isUserReal) - не частичный patch.*/
    @PutMapping("/users/{telegramId}")
    public ResponseEntity<?> updateUser(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("telegramId") long telegramId,
            @RequestBody UpdateUserRequest request) {
        try {
            String token = AdminAuthHeader.extractToken(authorization);
            User user = new User(telegramId, request.username(), request.nickname(),
                    request.totalScore(), request.isUserReal());
            if (request.isAdmin()) {
                user.becomeAdmin();
            }
            adminService.updateUser(token, user);
        } catch (AdminAuthenticationException e) {
            return ResponseEntity.status(401).body(new ErrorResponse(e.getMessage()));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        }
        return ResponseEntity.ok().build();
    }

    /** /admin/users/{telegramId} - DELETE запрос.*/
    @DeleteMapping("/users/{telegramId}")
    public ResponseEntity<?> deleteUser(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("telegramId") long telegramId) {
        try {
            String token = AdminAuthHeader.extractToken(authorization);
            adminService.deleteUser(token, telegramId);
        } catch (AdminAuthenticationException e) {
            return ResponseEntity.status(401).body(new ErrorResponse(e.getMessage()));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        }
        return ResponseEntity.ok().build();
    }

    // ---- Questions ----

    /** /admin/questions - POST запрос.
     * @param request - QuestionRequest {"text": "...", "answers": [...], "correctAnswerIndexes": [...]}
     */
    @PostMapping("/questions")
    public ResponseEntity<?> createQuestion(
            @RequestHeader("Authorization") String authorization,
            @RequestBody QuestionRequest request) {
        try {
            String token = AdminAuthHeader.extractToken(authorization);
            /// id игнорируется персистентностью на создании (БД сама генерирует),
            /// но Question - неизменяемый record и требует положительный id в конструкторе
            Question question = new Question(1, request.text(), request.answers(), request.correctAnswerIndexes());
            adminService.createQuestion(token, question);
        } catch (AdminAuthenticationException e) {
            return ResponseEntity.status(401).body(new ErrorResponse(e.getMessage()));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        }
        return ResponseEntity.ok().build();
    }

    /** /admin/questions/{id} - PUT запрос. Полная замена текста и вариантов ответа.*/
    @PutMapping("/questions/{id}")
    public ResponseEntity<?> updateQuestion(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("id") int id,
            @RequestBody QuestionRequest request) {
        try {
            String token = AdminAuthHeader.extractToken(authorization);
            Question question = new Question(id, request.text(), request.answers(), request.correctAnswerIndexes());
            adminService.updateQuestion(token, question);
        } catch (AdminAuthenticationException e) {
            return ResponseEntity.status(401).body(new ErrorResponse(e.getMessage()));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        }
        return ResponseEntity.ok().build();
    }

    /** /admin/questions/{id} - DELETE запрос.*/
    @DeleteMapping("/questions/{id}")
    public ResponseEntity<?> deleteQuestion(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("id") long id) {
        try {
            String token = AdminAuthHeader.extractToken(authorization);
            adminService.deleteQuestion(token, id);
        } catch (AdminAuthenticationException e) {
            return ResponseEntity.status(401).body(new ErrorResponse(e.getMessage()));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        }
        return ResponseEntity.ok().build();
    }

    /** /admin/questions/{id} - GET запрос.*/
    @GetMapping("/questions/{id}")
    public ResponseEntity<?> getQuestion(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("id") long id) {
        Question question;
        try {
            String token = AdminAuthHeader.extractToken(authorization);
            question = adminService.getQuestion(token, id);
        } catch (AdminAuthenticationException e) {
            return ResponseEntity.status(401).body(new ErrorResponse(e.getMessage()));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        }
        return ResponseEntity.ok(toResponse(question));
    }

    /** /admin/questions - GET запрос. Список всех вопросов.*/
    @GetMapping("/questions")
    public ResponseEntity<?> getAllQuestions(@RequestHeader("Authorization") String authorization) {
        List<Question> questions;
        try {
            String token = AdminAuthHeader.extractToken(authorization);
            questions = adminService.getAllQuestions(token);
        } catch (AdminAuthenticationException e) {
            return ResponseEntity.status(401).body(new ErrorResponse(e.getMessage()));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        }
        return ResponseEntity.ok(questions.stream().map(this::toResponse).toList());
    }

    // ---- mapping helpers ----

    private UserResponse toResponse(User user) {
        return new UserResponse(
                user.telegramId,
                user.getUsername(),
                user.getNickname(),
                user.getTotalScore(),
                user.isUserAdmin(),
                user.isUserReal()
        );
    }

    private QuestionResponse toResponse(Question question) {
        return new QuestionResponse(
                question.id(),
                question.text(),
                question.answers(),
                question.correctAnswerIndexes()
        );
    }
}
