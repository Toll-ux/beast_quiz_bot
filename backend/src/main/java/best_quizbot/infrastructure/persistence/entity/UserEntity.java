package best_quizbot.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;

@Entity
public class UserEntity {
    // put your code there :)
    @Column(name = "telegram_id", nullable = false)
    private Long telegram_id;

    public Long getTelegram_id() { return this.telegram_id; }
}
