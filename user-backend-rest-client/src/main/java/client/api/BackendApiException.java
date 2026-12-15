package client.api;

import org.springframework.http.HttpStatusCode;

/**
 * Исключение, обозначающее получение от backend HTTP-ответа с ошибочным статусом.
 *
 * <p>Содержит HTTP-статус и код ошибки, полученные из ответа backend,
 * а также сообщение об ошибке.
 *
 * <p>Используется для передачи информации об ошибках backend в client,
 * где исключение может быть обработано в соответствии с кодом ошибки.
 *
 * @see BackendUnavailableException
 */
public class BackendApiException extends RuntimeException {

    private final HttpStatusCode status;
    private final String code;

    /**
     * Создаёт исключение с HTTP-статусом, кодом и сообщением об ошибке.
     *
     * @param status HTTP-статус ответа backend
     * @param code код ошибки, переданный backend
     * @param message сообщение об ошибке
     */
    public BackendApiException(
            HttpStatusCode status,
            String code,
            String message) {

        super(message);
        this.status = status;
        this.code = code;
    }

    /**
     * Возвращает HTTP-статус ответа backend.
     *
     * @return HTTP-статус ошибки
     */
    public HttpStatusCode getStatus() {
        return status;
    }

    /**
     * Возвращает код ошибки, переданный backend.
     *
     * @return код ошибки
     */
    public String getCode() {
        return code;
    }
}