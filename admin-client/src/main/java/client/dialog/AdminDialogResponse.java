package client.dialog;

public record AdminDialogResponse(
        String message,
        boolean exitRequested
) {}