package best_quizbot.infrastructure.persistence.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;


import static org.junit.jupiter.api.Assertions.*;


@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class AdminCredentialsEntityTest {

    @Autowired
    private TestEntityManager entityManager;
    private AdminCredentialsEntity adminCredentialsEntity;

    private UserEntity userEntity;
    private final Long TgId = 123456789L;
    private final String passwordHash = "PasswordHash";

    @BeforeEach
    void setUp() {
        entityManager.clear();
        userEntity = new UserEntity(TgId);
        entityManager.persist(userEntity);
        entityManager.flush();

        userEntity.becomeAdmin();
        entityManager.flush();

        adminCredentialsEntity = entityManager.find(AdminCredentialsEntity.class, userEntity.getId());
        assertNotNull(adminCredentialsEntity, "Триггер должен был создать строку admin_credentials при промоуте");

        adminCredentialsEntity.setPasswordHash(passwordHash);
        entityManager.flush();
    }

    @DisplayName("Конструктор создает AdminCredentialsEntity с корректными значениями полей")
    @Test
    void constructorWithValidUserCreatesEntity(){
        AdminCredentialsEntity entity = new AdminCredentialsEntity(userEntity, passwordHash);
        assertEquals(userEntity.getId(), entity.getUserId());
        assertEquals(passwordHash, entity.getPasswordHash());
    }

    @DisplayName("Конструктор выбрасывает исключение при user == null")
    @Test
    void constructorWithNullUserThrows(){
        assertThrows(IllegalArgumentException.class,
                () -> new AdminCredentialsEntity(null, passwordHash)
        );
    }

    @DisplayName("Конструктор выбрасывает исключение, если у юзера ещё нет id (не сохранён в БД)")
    @Test
    void constructorWithTransientUserThrows(){
        UserEntity transientUser = new UserEntity(999L);
        assertThrows(IllegalArgumentException.class,
                () -> new AdminCredentialsEntity(transientUser, passwordHash)
        );
    }

    @DisplayName("Защищённый конструктор без аргументов (нужен JPA) не бросает исключение")
    @Test
    void noArgConstructorDoesNotThrow(){
        assertDoesNotThrow(() -> new AdminCredentialsEntity());
    }

    @DisplayName("Метод getUserId возвращает корректный UserId")
    @Test
    void getUserId() {
        assertDoesNotThrow(() -> adminCredentialsEntity.getUserId());
        assertNotNull(adminCredentialsEntity.getUserId());
        assertEquals(userEntity.getId(), adminCredentialsEntity.getUserId());
    }


    @DisplayName("Метод getPasswordHash возвращает корректный пароль")
    @Test
    void getPasswordHash() {
        assertDoesNotThrow(() -> adminCredentialsEntity.getPasswordHash());
        assertNotNull(adminCredentialsEntity.getPasswordHash());
        assertEquals(passwordHash, adminCredentialsEntity.getPasswordHash());
    }


    @DisplayName("Метод setPasswordHash выбрасывает исключение при значении null")
    @Test
    void setPasswordHashWithNull(){
        assertThrows(IllegalArgumentException.class,
                () -> adminCredentialsEntity.setPasswordHash(null)
        );
    }

    @DisplayName("Метод setPasswordHash выбрасывает исключение при значении пустой строки")
    @Test
    void setPasswordHashWithBlankString(){
        assertThrows(IllegalArgumentException.class,
                () -> adminCredentialsEntity.setPasswordHash("")
        );
        assertThrows(IllegalArgumentException.class,
                () -> adminCredentialsEntity.setPasswordHash(" ")
        );
        assertThrows(IllegalArgumentException.class,
                () -> adminCredentialsEntity.setPasswordHash(" \n\t")
        );
    }

    @DisplayName("Метод setPasswordHash успешно устанавливает новое валидное значение хэша пароля")
    @Test
    void setPasswordHashWithValid(){
        String newValidPass = "Very very valid password";
        assertDoesNotThrow(() -> adminCredentialsEntity.setPasswordHash(newValidPass));
        assertNotNull(adminCredentialsEntity.getPasswordHash());
        assertEquals(newValidPass, adminCredentialsEntity.getPasswordHash());
    }

    @DisplayName("После промоута триггер создаёт строку, а установленный пароль сохраняется и перечитывается из БД")
    @Test
    void shouldPersistAndLoadAdminCredentials() {
        Long telegramId = 987654321L;
        String password = "test test";

        UserEntity user = new UserEntity(telegramId);
        entityManager.persist(user);
        entityManager.flush();

        user.becomeAdmin();
        entityManager.flush();

        AdminCredentialsEntity credentials = entityManager.find(AdminCredentialsEntity.class, user.getId());
        assertNotNull(credentials);
        credentials.setPasswordHash(password);
        entityManager.flush();

        entityManager.clear();

        AdminCredentialsEntity loadedCredentials =
                entityManager.find(AdminCredentialsEntity.class, user.getId());

        assertNotNull(loadedCredentials);
        assertEquals(user.getId(), loadedCredentials.getUserId());
        assertEquals(password, loadedCredentials.getPasswordHash());
    }


    @DisplayName("Entity успешно обновляет passwordHash и сохраняет изменения в базу данных")
    @Test
    void shouldUpdatePasswordHashAndPersistChanges() {
        String newPassword = "insane strong pswd";

        adminCredentialsEntity.setPasswordHash(newPassword);

        entityManager.flush();
        entityManager.clear();

        AdminCredentialsEntity loadedCredentials =
                entityManager.find(
                        AdminCredentialsEntity.class,
                        userEntity.getId()
                );

        assertNotNull(loadedCredentials);
        assertEquals(newPassword, loadedCredentials.getPasswordHash());
    }


    @DisplayName("Триггер создаёт строку admin_credentials с password_hash == NULL сразу после промоута, до setPasswordHash")
    @Test
    void triggerCreatesRowWithNullPasswordHashOnPromote() {
        UserEntity user = new UserEntity(111222333L);
        entityManager.persist(user);
        entityManager.flush();

        user.becomeAdmin();
        entityManager.flush();

        AdminCredentialsEntity credentials = entityManager.find(AdminCredentialsEntity.class, user.getId());

        assertNotNull(credentials, "Триггер должен был создать строку admin_credentials при промоуте");
        assertNull(credentials.getPasswordHash(), "Сразу после промоута пароль не должен быть задан");
    }

    @DisplayName("setPasswordHash успешно переводит пароль из состояния «не задан» (null) в валидное значение")
    @Test
    void setPasswordHashTransitionsFromNullToValid() {
        UserEntity user = new UserEntity(444555666L);
        entityManager.persist(user);
        entityManager.flush();

        user.becomeAdmin();
        entityManager.flush();

        AdminCredentialsEntity credentials = entityManager.find(AdminCredentialsEntity.class, user.getId());
        assertNull(credentials.getPasswordHash(), "Исходное состояние должно быть «пароль не задан»");

        String initialPassword = "initial password";
        credentials.setPasswordHash(initialPassword);
        entityManager.flush();
        entityManager.clear();

        AdminCredentialsEntity loaded = entityManager.find(AdminCredentialsEntity.class, user.getId());
        assertNotNull(loaded);
        assertEquals(initialPassword, loaded.getPasswordHash());
    }

    @DisplayName("БД отклоняет вставку admin_credentials с NULL user_id (первичный ключ)")
    @Test
    void nativeInsertWithNullUserIdThrows() {
        assertThrows(Exception.class, () ->
                entityManager.getEntityManager()
                        .createNativeQuery("""
                    INSERT INTO admin_credentials
                    (user_id, password_hash)
                    VALUES (NULL, NULL)
                """)
                        .executeUpdate()
        );
    }


    @DisplayName("Разжалование юзера (становится NORMAL_PLAYER) триггером удаляет строку admin_credentials")
    @Test
    void demotingUserDeletesAdminCredentials() {
        Long userId = userEntity.getId();
        assertNotNull(entityManager.find(AdminCredentialsEntity.class, userId));

        userEntity.becomeNormalUser();
        entityManager.flush();
        entityManager.clear();

        assertNull(entityManager.find(AdminCredentialsEntity.class, userId),
                "Триггер trg_delete_admin_credentials_on_demote должен удалить credentials при разжаловании");
        assertNotNull(entityManager.find(UserEntity.class, userId), "Сам юзер при разжаловании не удаляется");
    }

}
