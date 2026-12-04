package best_quizbot.infrastructure.persistence.mapper;

import best_quizbot.domain.AdminCredentials;
import best_quizbot.infrastructure.persistence.entity.AdminCredentialsEntity;
import org.springframework.stereotype.Component;

@Component
public class AdminCredentialsMapper {

    /**
     * Преобразует доменные учетные данные администратора в сущность для сохранения в базе данных.
     *
     * @param entity сущность учетных данных администратора
     * @return domain доменная модель учетных данных администратора
     */
    public AdminCredentials toDomain(AdminCredentialsEntity entity) {
        if (entity == null) {
            return null;
        }
        return new AdminCredentials(entity.getUserId(), entity.getPasswordHash());
    }


    /**
     * Преобразует доменные учетные данные администратора в сущность для сохранения в базе данных.
     *
     * @param domain - сущность домена AdminCredentials
     * @return entity - сущность AdminCredentialsEntity
     */
    public AdminCredentialsEntity toEntity(AdminCredentials domain) {
        if (domain == null) {
            return null;
        }
        return new AdminCredentialsEntity(domain.getTelegramId(), domain.getPasswordHash());
    }

}
