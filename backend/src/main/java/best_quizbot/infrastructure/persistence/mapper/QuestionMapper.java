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
     */
    public QuestionEntity toEntity(Question question) {
        QuestionEntity questionEntity = new QuestionEntity(question.text(), new ArrayList<>());
        ArrayList<QuestionAnswersEntity> answerEntities = new ArrayList<>();

        for (int i = 0; i < question.answers().size(); i++) {
            String answerText = question.answers().get(i);
            boolean isCorrect = question.correctAnswerIndexes().contains(i);

            QuestionAnswersEntity answerEntity =
                    new QuestionAnswersEntity(
                            questionEntity,
                            i,
                            answerText,
                            isCorrect
                    );
            answerEntities.add(answerEntity);
        }

        // Устанавливаем созданные ответы в вопрос для сохранения связи между сущностями.
        questionEntity.setAnswers(answerEntities);
        return questionEntity;
    }

    /**
     * Преобразует сущность из базы данных в доменную модель вопроса.
     * Извлекает тексты ответов и собирает индексы правильных ответов.
     *
     * @param questionEntity сущность вопроса с ответами
     * @return доменная модель вопроса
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
     */
    public List<Question> toDomainList(List<QuestionEntity> questionEntities) {
        return questionEntities.stream()
                .map(this::toDomain)
                .toList();
    }
}
