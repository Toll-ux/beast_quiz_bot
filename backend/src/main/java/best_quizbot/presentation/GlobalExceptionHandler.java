package best_quizbot.presentation;

import best_quizbot.application.admin.AdminAuthenticationException;
import best_quizbot.presentation.admin_rest_controller.AdminAuthController;
import best_quizbot.presentation.admin_rest_controller.AdminEndPointsController;
import best_quizbot.presentation.user_rest_controller.QuizRestController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.HandlerMethod;

import java.util.NoSuchElementException;

@RestControllerAdvice(assignableTypes = {
        AdminAuthController.class, QuizRestController.class, AdminEndPointsController.class
})
public class GlobalExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Обрабатывает ошибки аутентификации и формирует ответ с HTTP 401 Unauthorized.
     *
     * @param e исключение аутентификации, вызвавшее обработку ошибки
     * @return ответ с телом ErrorResponse, содержащим код AUTHENTICATION_ERROR и сообщение об ошибке аутентификации
     */
    @ExceptionHandler(AdminAuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAdminAuthenticationException(
            AdminAuthenticationException e) {

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                new ErrorResponse(
                        "AUTHENTICATION_ERROR",
                        "Ошибка аутентификации"
                )
        );
    }

    /**
     * Некорректные входные аргументы.
     * HTTP 400 Bad Request.
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(
            IllegalArgumentException e) {

        return ResponseEntity.badRequest().body(
                new ErrorResponse(
                        "INVALID_ARGUMENT",
                        "Некорректные входные данные"
                )
        );
    }

    /**
     * Отсутствует обязательный заголовок запроса (например, Authorization).
     * HTTP 400 Bad Request.
     */
    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ErrorResponse> handleMissingRequestHeader(
            MissingRequestHeaderException e) {

        return ResponseEntity.badRequest().body(
                new ErrorResponse(
                        "INVALID_ARGUMENT",
                        "Некорректные входные данные"
                )
        );
    }

    /**
     * Нарушение бизнес-ограничений или некорректное состояние.
     * В QuizRestController (нет активного квиза и т.п.) — HTTP 409 Conflict,
     * в остальных контроллерах — HTTP 400 Bad Request.
     */
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> handleIllegalState(
            IllegalStateException e, HandlerMethod handlerMethod) {

        HttpStatus status = handlerMethod.getBeanType().equals(QuizRestController.class)
                ? HttpStatus.CONFLICT
                : HttpStatus.BAD_REQUEST;

        return ResponseEntity.status(status).body(
                new ErrorResponse(
                        "INVALID_STATE",
                        "Операция невозможна в текущем состоянии квиза"
                )
        );
    }

    /**
     * Неожиданные внутренние ошибки:
     * Ошибка обращения к элементам списка;
     * Отсутствие ожидаемых данных;
     * Ошибка обработки null.
     * HTTP 500 Internal Server Error.
     */
    @ExceptionHandler({
            NullPointerException.class,
            IndexOutOfBoundsException.class,
            NoSuchElementException.class
    })
    public ResponseEntity<ErrorResponse> handleInternalError(
            Exception e) {

        log.error("Unexpected internal backend error", e);

        return ResponseEntity.internalServerError().body(
                new ErrorResponse(
                        "INTERNAL_ERROR",
                        "Внутренняя ошибка сервера"
                )
        );
    }

    /**
     * Обработка остальных неожиданных исключений.
     * HTTP 500 Internal Server Error.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception e) {

        log.error("Unexpected backend error", e);

        return ResponseEntity.internalServerError().body(
                new ErrorResponse(
                        "INTERNAL_ERROR",
                        "Внутренняя ошибка сервера"
                )
        );
    }

}