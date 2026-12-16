package best_quizbot.presentation.admin_rest_controller;

import best_quizbot.application.admin.AdminAuthService;
import best_quizbot.application.admin.AdminAuthenticationException;
import best_quizbot.application.admin.AdminService;
import best_quizbot.application.port.AdminQuestionRepository;
import best_quizbot.application.port.AdminQuestionView;
import best_quizbot.application.port.AdminUserRepository;
import best_quizbot.application.port.AdminUserView;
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
            User user = new User(null, "", "", request.Score(), false);
            user.setNickname(request.nickname());
            user.setUsername(request.username());
            adminService.saveFakeUser(token, user);
        } catch (AdminAuthenticationException e) {
            return ResponseEntity.status(401).body(new ErrorResponse(e.getMessage()));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        }
        return ResponseEntity.ok().build();
    }
    /** /admin/users/{id} - GET запрос.
     * @param id db-id (первичный ключ в БД) юзера, а не telegramId — так доступны и фейковые
     *           юзеры, у которых telegramId == null
     * @return 404, если юзера с таким id нет
     */
    @GetMapping("/users/{id}")
    public ResponseEntity<?> getUserById(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("id") long id) {
        Optional<AdminUserView> user;
        try {
            String token = AdminAuthHeader.extractToken(authorization);
            user = adminService.getUserById(token, id);
        } catch (AdminAuthenticationException e) {
            return ResponseEntity.status(401).body(new ErrorResponse(e.getMessage()));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        }
        return user.<ResponseEntity<?>>map(u -> ResponseEntity.ok(toResponse(u)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /** /admin/users - GET запрос. Список всех юзеров (реальных и фейковых) вместе с их db-id.*/
    @GetMapping("/users")
    public ResponseEntity<?> getAllUsers(@RequestHeader("Authorization") String authorization) {
        List<AdminUserView> users;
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

    /** /admin/users/{id} - PUT запрос. Полная замена данных юзера
     * (включая роль admin/normal и isUserReal) - не частичный patch. telegramId в теле
     * запроса не передаётся и этим эндпоинтом не меняется — читается из уже существующей
     * записи по id, чтобы клиент не мог случайно "переподключить" юзера к другому telegramId.
     * @param id db-id юзера, которого нужно обновить, а не telegramId
     * @param request новые данные юзера (без telegramId — он read-only)
     * @return 404, если юзера с таким id нет; 400, если request.isUserReal() не совпадает
     *         с реальным статусом записи (например, пытается превратить настоящего юзера
     *         в фейкового без изменения telegramId)
     */
    @PutMapping("/users/{id}")
    public ResponseEntity<?> updateUser(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("id") long id,
            @RequestBody UpdateUserRequest request) {
        try {
            String token = AdminAuthHeader.extractToken(authorization);
            Optional<AdminUserView> existing = adminService.getUserById(token, id);
            if (existing.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            Long telegramId = existing.get().user().telegramId;
            User user = new User(telegramId, request.username(), request.nickname(),
                    request.totalScore(), request.isUserReal());
            if (request.isAdmin()) {
                user.becomeAdmin();
            }
            adminService.updateUser(token, new AdminUserView(id, user));
        } catch (AdminAuthenticationException e) {
            return ResponseEntity.status(401).body(new ErrorResponse(e.getMessage()));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        }
        return ResponseEntity.ok().build();
    }

    /** /admin/users/{id} - DELETE запрос.
     * @param id db-id юзера, которого нужно удалить, а не telegramId
     * @return 400, если юзера с таким id нет (в отличие от GET/PUT, которые для
     *         отсутствующего id возвращают 404 — здесь ошибка приходит как
     *         IllegalArgumentException из репозитория и мапится на 400)
     */
    @DeleteMapping("/users/{id}")
    public ResponseEntity<?> deleteUser(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("id") long id) {
        try {
            String token = AdminAuthHeader.extractToken(authorization);
            adminService.deleteUser(token, id);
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
    public ResponseEntity<?> archiveQuestion(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("id") long id) {
        try {
            String token = AdminAuthHeader.extractToken(authorization);
            adminService.archiveQuestion(token, id);
        } catch (AdminAuthenticationException e) {
            return ResponseEntity.status(401).body(new ErrorResponse(e.getMessage()));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
        }
        return ResponseEntity.ok().build();
    }

    /** /admin/questions/{id}/restore - POST запрос. Возвращает вопрос из архива,
     * операция обратная DELETE /admin/questions/{id}. Для активного вопроса ничего не меняет.
     *
     * @param authorization заголовок "Authorization: Bearer &lt;token&gt;"
     * @param id id вопроса, который нужно восстановить
     * @return 200 при успехе; 401 при невалидном токене; 400, если вопроса с таким id нет
     */
    @PostMapping("/questions/{id}/restore")
    public ResponseEntity<?> restoreQuestion(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("id") long id){
        try {
            String token = AdminAuthHeader.extractToken(authorization);
            adminService.restoreQuestion(token, id);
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
        AdminQuestionView question;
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
        List<AdminQuestionView> questions;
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

    /** @param user db-id юзера вместе с его доменными данными — db-id нужен отдельно,
     *              так как {@link User} сам его не хранит */
    private UserResponse toResponse(AdminUserView user) {
        return new UserResponse(
                user.id(),
                user.user().telegramId,
                user.user().getUsername(),
                user.user().getNickname(),
                user.user().getTotalScore(),
                user.user().isUserAdmin(),
                user.user().isUserReal()
        );
    }

    private QuestionResponse toResponse(AdminQuestionView question) {
        return new QuestionResponse(
                question.question().id(),
                question.question().text(),
                question.question().answers(),
                question.question().correctAnswerIndexes(),
                question.archivedAt() == null ? null : question.archivedAt().toString()
        );
    }
}
