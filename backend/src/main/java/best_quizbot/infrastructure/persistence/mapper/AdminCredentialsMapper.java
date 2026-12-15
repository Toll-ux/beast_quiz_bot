package best_quizbot.infrastructure.persistence.mapper;

import best_quizbot.domain.AdminCredentials;
import best_quizbot.infrastructure.persistence.entity.AdminCredentialsEntity;
import best_quizbot.infrastructure.persistence.entity.UserEntity;
import org.springframework.stereotype.Component;

@Component
public class AdminCredentialsMapper {

    /**
     * Преобразует сущность учетных данных администратора из базы данных в доменную модель.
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
     * UserEntity передаётся отдельно (как и в AdminSessionMapper.toEntity) — маппер сам
     * не ходит в базу за юзером по id, это ответственность репозитория. @MapsId требует
     * именно саму ассоциацию, а не только её id.
     *
     * @param domain - доменная модель AdminCredentials
     * @param user - сущность юзера, которому принадлежат эти credentials
     * @return entity - сущность AdminCredentialsEntity, либо null если domain == null
     */
    public AdminCredentialsEntity toEntity(AdminCredentials domain, UserEntity user) {
        if (domain == null) {
            return null;
        }
        return new AdminCredentialsEntity(user, domain.getPasswordHash());
    }

}
