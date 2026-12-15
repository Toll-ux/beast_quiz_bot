package client.dialog;

/**
 * record с ответом админу на его действие в админском клиенте
 *
 * @param message - сообщение, выдаваемое админу клиентом
 * @param exitRequested - был ли запрошен выход из клиента
 */
public record AdminDialogResponse(
        String message,
        boolean exitRequested
) {}