package client.dialog;

/**
 * Перечисление состояний диалога с админом
 *
 * MAIN_MENU - админ в меню
 * WAITING_FOR_LOGIN_PASSWORD - админ выбрал авторизоваться и клиент ждет пароля
 * WAITING_FOR_INITIAL_PASSWORD - админ устанавливает первоначальный пароль и клиент ждет пароля
 */
public enum AdminDialogState {
    MAIN_MENU,
    WAITING_FOR_LOGIN_PASSWORD,
    WAITING_FOR_INITIAL_PASSWORD
}
