package best_quizbot.infrastructure.persistence.mapper;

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
        return questionEntities.stream()
                .map(this::toDomain)
                .toList();
    }
}
