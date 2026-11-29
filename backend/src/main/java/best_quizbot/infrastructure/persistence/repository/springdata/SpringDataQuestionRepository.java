package best_quizbot.infrastructure.persistence.repository.springdata;

import best_quizbot.infrastructure.persistence.entity.QuestionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SpringDataQuestionRepository extends JpaRepository<QuestionEntity, Long> {
    /**
     * Retrieves random questions that have not yet been
     * used in the specified quiz.
     */
    @Query(value = """
        SELECT * FROM questions
        ORDER BY RANDOM()
        LIMIT :questionsCount
        """, nativeQuery = true)
    public List<QuestionEntity> findQuestionsUnique(
            @Param("questionsCount") int questionsCount
    );
}
