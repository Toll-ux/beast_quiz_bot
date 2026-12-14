package best_quizbot.domain;

import java.util.Set;

/**Domain - класс, который хранит результат проверки
 * ответа пользователя на вопрос викторины
 *
 * @param correct - правильно ли пользователь ответил
 * @param selectedAnswers - какие варианты ответа выбрал пользователь
 * @param correctAnswers - какие варианты ответа являются правильными
 */
public record AnswerResult(
        boolean correct,
        Set<Integer> selectedAnswers,
        Set<Integer> correctAnswers) {

    @Override
    public Set<Integer> selectedAnswers(){
        return Set.copyOf(selectedAnswers);
    }

    @Override
    public Set<Integer> correctAnswers(){
        return Set.copyOf(correctAnswers);
    }

}