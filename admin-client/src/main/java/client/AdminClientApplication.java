package client;

import client.dialog.AdminDialogHandler;
import client.dialog.AdminDialogResponse;
import client.api.AdminBackendRestClient;

import java.io.InputStream;
import java.io.PrintStream;
import java.util.Scanner;
import java.util.function.Function;

public class AdminClientApplication {

    private static final String DEFAULT_URL =
            "http://localhost:8082";

    public static void main(String[] args) {

        String url = args.length > 0
                ? args[0]
                : DEFAULT_URL;

        run(
                System.in,
                System.out,
                telegramId -> new AdminDialogHandler(
                        new AdminBackendRestClient(url),
                        telegramId
                )
        );
    }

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
