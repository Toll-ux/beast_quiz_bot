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
     * Returns a list of random, non-repeating questions from the database.
     *
     * Initially, ensures that questions within the returned list are unique.
     * In the future, this method may be extended to prevent questions from
     * repeating within a quiz session or for a specific user during a
     * configurable time period.
     *
     * @param questionsCount the number of questions to retrieve
     * @return a list of random questions; may contain fewer questions
     *         than requested if the database does not contain enough
     */
    /** TODO: Вставить нужный запрос
     * Когда все доделаю добавить
     * SELECT q.*
     * FROM questions q
     * WHERE q.id NOT IN (
     *     SELECT sq.question_id
     *     FROM session_questions sq
     *     WHERE sq.session_id = :sessionId
     * )
     * ORDER BY RANDOM()
     * LIMIT :questionsCount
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
