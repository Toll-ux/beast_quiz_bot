//TODO::никто не знает, зачем этот файл был создан, но если надо его использовать
// напишите тесты для него пж
//
// package best_quizbot.infrastructure.persistence.mapper;
//
//import best_quizbot.domain.AnswerResult;
//import best_quizbot.infrastructure.persistence.entity.AnswerResultEntity;
//import best_quizbot.infrastructure.persistence.entity.QuestionAnswersEntity;
//import best_quizbot.infrastructure.persistence.entity.QuizSessionQuestionEntity;
//
//import org.springframework.stereotype.Component;
//
//import java.time.LocalDateTime;
//import java.util.Comparator;
//import java.util.List;
//import java.util.Objects;
//import java.util.Set;
//import java.util.stream.Collectors;
//import java.util.stream.IntStream;
//
//@Component
//public class AnswerResultMapper {
//
//    public List<AnswerResultEntity> toEntities(
//            AnswerResult answerResult,
//            QuizSessionQuestionEntity sessionQuestion,
//            LocalDateTime answeredAt
//    ) {
//        Objects.requireNonNull(answerResult);
//        Objects.requireNonNull(sessionQuestion);
//        Objects.requireNonNull(answeredAt);
//
//        List<QuestionAnswersEntity> options =
//                sessionQuestion.getQuestion()
//                        .getAnswers()
//                        .stream()
//                        .sorted(Comparator.comparingInt(
//                                QuestionAnswersEntity::getPosition
//                        ))
//                        .toList();
//
//        Set<Integer> selectedIndexes =
//                answerResult.selectedAnswers();
//
//        return selectedIndexes.stream()
//                .map(index -> {
//                    if (index < 0 || index >= options.size()) {
//                        throw new IllegalArgumentException(
//                                "Invalid selected answer index: " + index
//                        );
//                    }
//
//                    QuestionAnswersEntity selectedOption =
//                            options.get(index);
//
//                    return new AnswerResultEntity(
//                            sessionQuestion,
//                            selectedOption,
//                            answeredAt
//                    );
//                })
//                .toList();
//    }
//
//    public AnswerResult toDomain(
//            List<AnswerResultEntity> entities
//    ) {
//        Objects.requireNonNull(entities);
//
//        if (entities.isEmpty()) {
//            throw new IllegalArgumentException(
//                    "Answer result entities cannot be empty"
//            );
//        }
//
//        QuizSessionQuestionEntity sessionQuestion =
//                entities.getFirst().getSession_question();
//
//        if (entities.stream().anyMatch(
//                entity -> entity.getSession_question() != sessionQuestion
//        )) {
//            throw new IllegalArgumentException(
//                    "All answer results must belong to the same session question"
//            );
//        }
//
//        List<QuestionAnswersEntity> options =
//                sessionQuestion.getQuestion()
//                        .getAnswers()
//                        .stream()
//                        .sorted(Comparator.comparingInt(
//                                QuestionAnswersEntity::getPosition
//                        ))
//                        .toList();
//
//        Set<Integer> selectedIndexes = entities.stream()
//                .map(entity -> entity.getSelected_option().getPosition())
//                .collect(Collectors.toSet());
//
//        Set<Integer> correctIndexes = IntStream
//                .range(0, options.size())
//                .filter(index -> options.get(index).isCorrect())
//                .boxed()
//                .collect(Collectors.toSet());
//
//        boolean correct = selectedIndexes.equals(correctIndexes);
//
//        return new AnswerResult(
//                correct,
//                selectedIndexes,
//                correctIndexes
//        );
//    }
//}