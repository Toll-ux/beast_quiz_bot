package client.api;

/**
 * Исключение, обозначающее невозможность установить соединение с backend
 * или получить от него ответ вследствие сетевой ошибки.
 *
 * <p>Возникает при ошибках взаимодействия с backend, например, если сервер
 * недоступен или истекло время ожидания ответа.
 *
 * @see BackendApiException
 */
public class BackendUnavailableException extends RuntimeException {

    /**
     * Создаёт исключение с указанным сообщением и исходной причиной ошибки.
     *
     * @param message описание ошибки
     * @param cause исходное исключение, вызвавшее ошибку соединения
     */
    public BackendUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}