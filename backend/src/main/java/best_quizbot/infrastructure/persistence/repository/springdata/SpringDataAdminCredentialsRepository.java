package best_quizbot.infrastructure.persistence.repository.springdata;

import best_quizbot.infrastructure.persistence.entity.AdminCredentialsEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**Spring Data доступ к admin_credentials. Id — внутренний userId (shared PK с users.id).*/
@Repository
public interface SpringDataAdminCredentialsRepository extends JpaRepository<AdminCredentialsEntity, Long> {

}
