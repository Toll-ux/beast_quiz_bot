package best_quizbot.infrastructure.persistence.mapper;

import best_quizbot.application.port.AdminQuestionView;
import best_quizbot.domain.Question;
import best_quizbot.infrastructure.persistence.entity.QuestionAnswersEntity;
import best_quizbot.infrastructure.persistence.entity.QuestionEntity;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class QuestionMapper {
    /**
     * Преобразует доменный вопрос в сущность для сохранения в базе данных.
     * Для каждого ответа создаёт сущность и отмечает, является ли он правильным.
     *
     * @param question доменная модель вопроса
     * @return сущность вопроса вместе со связанными сущностями ответов
     * @throws IllegalArgumentException если text равен null или пустой;
     *                                  если позиция какого-то из элементов answers
     *                                   равна null или некорректна;
     *                                  если текст какого-то из элементов answers
     *                                   равен null или пустой;
     * @throws NullPointerException если question равен null
     */
    public QuestionEntity toEntity(Question question) {
        if (question == null) {
            return null;
        }

        QuestionEntity questionEntity = new QuestionEntity(question.text());

        for (int i = 0; i < question.answers().size(); i++) {
            questionEntity.addAnswer(
                           i,
                           question.answers().get(i),
                           question.correctAnswerIndexes().contains(i)
           );
        }
        return questionEntity;
    }

    /**
     * Преобразует сущность из базы данных в доменную модель Question.
     * Извлекает тексты ответов и собирает индексы правильных ответов,
     * сохраняя исходный порядок
     *
     * @param questionEntity сущность вопроса с ответами
     * @return доменная модель вопроса
     * @throws IllegalArgumentException если данные не соответствуют
     *                                  ограничениям доменной модели Question
     */
    public Question toDomain(QuestionEntity questionEntity) {
        if (questionEntity == null) {
            return null;
        }

        // Получаем тексты ответов, сохраняя их порядок.
        List<String> answers = questionEntity.getAnswers()
                .stream()
                .map(QuestionAnswersEntity::getText)
                .toList();

        Set<Integer> correctAnswerIndexes = new HashSet<>();

        // По порядку ответов определяем индексы тех, которые помечены правильными.
        for (int i = 0; i < questionEntity.getAnswers().size(); i++) {
            QuestionAnswersEntity answer =
                    questionEntity.getAnswers().get(i);

            if (answer.isCorrect()) {
                correctAnswerIndexes.add(i);
            }
        }

        return new Question(
                questionEntity.getId(),
                questionEntity.getText(),
                answers,
                correctAnswerIndexes
        );
    }

    /**
     * Преобразует список сущностей вопросов в список доменных моделей.
     *
     * @param questionEntities список сущностей вопросов
     * @return список доменных моделей вопросов
     * @throws IllegalArgumentException если данные какого-то из элементов не соответствуют
     *                                  ограничениям доменной модели Question
     */
    public List<Question> toDomainList(List<QuestionEntity> questionEntities) {
        if (questionEntities == null) {
            return null;
        }

        return questionEntities.stream()
                .map(this::toDomain)
                .toList();
    }

    /**
     * Переносит изменения доменного вопроса в уже существующую сущность.
     * Старые варианты ответа удаляются (orphanRemoval), новые добавляются через addAnswer,
     * чтобы у них была верная обратная ссылка на эту же сущность вопроса.
     *
     * Внимание: если новые ответы переиспользуют те же position, что были у старых,
     * вызывающий код обязан сохранить (flush) удаление старых ответов — через
     * {@link #clearAnswers} — до того, как добавлять новые через {@link #applyAnswers}.
     * Иначе Hibernate в одном флаше выполнит INSERT новых раньше DELETE старых и упадёт на
     * UNIQUE(question_id, position). Этот метод вызывает оба шага подряд без флаша между
     * ними и годится только тогда, когда позиции заведомо не пересекаются (например, сущность
     * ещё не сохранена в БД).
     *
     * @param questionEntity существующая сущность вопроса, которую нужно обновить
     * @param question доменная модель вопроса с новыми данными
     */
    public void updateQuestion(QuestionEntity questionEntity, Question question) {
        if (questionEntity == null || question == null) {
            return;
        }

        questionEntity.setText(question.text());
        clearAnswers(questionEntity);
        applyAnswers(questionEntity, question);
    }

    /** Удаляет все текущие варианты ответа у сущности (готовит её к {@link #applyAnswers}).*/
    public void clearAnswers(QuestionEntity questionEntity) {
        questionEntity.clearAnswers();
    }

    /** Добавляет варианты ответа из доменной модели вопроса в сущность.*/
    public void applyAnswers(QuestionEntity questionEntity, Question question) {
        for (int i = 0; i < question.answers().size(); i++) {
            questionEntity.addAnswer(
                    i,
                    question.answers().get(i),
                    question.correctAnswerIndexes().contains(i)
            );
        }
    }

    /**
     * Преобразует QuestionEntity в {@link AdminQuestionView} — доменный вопрос
     * вместе с временем архивации, которого сам {@link Question} не хранит.
     *
     * @param qe сущность вопроса из БД
     * @return представление для админского API; null, если qe == null (как и {@link #toDomain})
     */
    public AdminQuestionView toAdminQuestionView(QuestionEntity qe){
        if (qe == null)
            return null;

        return new AdminQuestionView(toDomain(qe), qe.getArchivedAt());
    }
}
