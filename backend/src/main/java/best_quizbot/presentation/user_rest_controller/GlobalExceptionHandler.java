package best_quizbot.presentation.user_rest_controller;

import best_quizbot.presentation.user_rest_controller.dto.response.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.NoSuchElementException;

@RestControllerAdvice(assignableTypes = QuizRestController.class)
public class GlobalExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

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
     * Нарушение бизнес-ограничений или некорректное состояние.
     * HTTP 409 Conflict.
     */
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> handleIllegalState(
            IllegalStateException e) {

        return ResponseEntity.status(HttpStatus.CONFLICT).body(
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