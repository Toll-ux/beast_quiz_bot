package client;

import client.dialog.AdminDialogHandler;
import client.dialog.AdminDialogResponse;
import config.AdminClientConfig;

import java.io.InputStream;
import java.io.PrintStream;
import java.util.Scanner;
import java.util.function.Function;

/**
 * Консольное приложение для администрированя.
 *
 * Приложение запрашивает у админа Telegram ID, создаёт обработчик
 * диалога админа и дает взаимодействие с ним через консоль.
 * Все введённые команды передаются в {@link AdminDialogHandler},
 * а полученные ответы выводятся в консоль.
 */
public class AdminClientApplication {

    private static final String DEFAULT_URL =
            "http://localhost:8082";

    /**
     * Точка входа в приложение.
     *
     * Получает URL бэкенда из аргументов командной строки.
     * Если URL не указан, используется DEFAULT_URL.
     * После этого запускает консольное взаимодействие,
     * создавая {@link AdminDialogHandler} для введённого Telegram ID.
     *
     * @param args аргументы командной строки; первый аргумент — URL бэкенда
     */
    public static void main(String[] args) {
        String url = (args.length > 0) ? args[0]: DEFAULT_URL;
        run(System.in, System.out, telegramId ->
                new AdminDialogHandler(
                        AdminClientConfig.createBackendRestClient(url),
                        telegramId
                )
        );
    }

    /**
     * Запускает консольное взаимодействие с административной частью приложения.
     *
     * Сначала запрашивает Telegram ID пользователя и проверяет,
     * что введённое значение является int.
     * После успешного ввода создаёт хэндлер диалога с помощью
     * фабрики.
     *
     * Выводит краткую инструкцию по началу работы и запускает
     * цикл обработки команд. Каждая команда передаётся обработчику,
     * а полученное сообщение выводится на консоль.
     * Если обработчик возвращает ответ с признаком завершения,
     * цикл прекращается.
     *
     * @param inputStream поток ввода, используемый для чтения данных админа
     * @param outputStream поток вывода, используемый для отображения сообщений
     * @param handlerFactory фабрика создания {@link AdminDialogHandler}
     *                       по Telegram ID админа
     */
    static void run(
            InputStream inputStream,
            PrintStream outputStream,
            Function<Long, AdminDialogHandler> handlerFactory
    ) {

        try (Scanner scanner = new Scanner(inputStream)) {

            outputStream.println("Welcome to the Quiz-bot Admin Console!");
            outputStream.print("Enter your Telegram ID: ");

            long telegramId;

            while (true) {
                String input = scanner.nextLine().trim();

                try {
                    telegramId = Long.parseLong(input);
                    break;
                } catch (NumberFormatException e) {
                    outputStream.println("Invalid Telegram ID. Please enter an integer number in a single line with no spaces.");
                    outputStream.print("Enter your Telegram ID: ");
                }
            }

            AdminDialogHandler handler =
                    handlerFactory.apply(telegramId);

            outputStream.println("""
                    
                    Enter 'login' to authenticate.
                    Enter 'set-password' to set your initial password.
                    Enter 'h' to see all available commands.
                    Enter 'q' to quit.
                    """);

            while (scanner.hasNextLine()) {

                outputStream.print("> ");

                String input = scanner.nextLine();

                AdminDialogResponse response =
                        handler.handleMessage(input);

                outputStream.println(response.message());

                if (response.exitRequested()) {
                    break;
                }
            }
        }
    }
}
