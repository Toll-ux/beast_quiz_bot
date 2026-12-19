package best_quizbot.application;

import best_quizbot.application.port.QuestionRepository;
import best_quizbot.application.user.dto.QuestionView;
import best_quizbot.domain.Question;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class FakeQuestionRepo implements QuestionRepository {

    public final List<Question> questions = List.of(
            new Question(1, "Сколько планет в Солнечной системе?", List.of("7", "8", "9", "10"), Set.of(1)),
            new Question(2, "Было 3 козла. Сколько?", List.of("1", "3", "Числа Каталана", "> 0"), Set.of(0, 2, 3)),
            new Question(3, "Если то; То Почему?", List.of("123", "WQE", "Durka"), Set.of(2))
    );

    public boolean isOutputNull = false;
    public boolean isOutputEmpty = false;

    /**Вопрос не рандомный, но название метода должно соответствовать интерфейсу*/
    @Override
    public List<Question> findRandomQuestions(int questionsCount) {
        if (isOutputNull) return null;
        if (isOutputEmpty) return List.of();

        if (questionsCount <= 0 )
        {
            throw new IllegalArgumentException("QuestionCount must be positive");
        }
        if (questionsCount > questions.size())
        {
            throw new IllegalArgumentException("More questions were requested than are available");
        }
        //Возвращаем независимый список, а не представление части исходного
        return new ArrayList<>(questions.subList(0, questionsCount));
    }

    /**
     * Флаги isOutputNull / isOutputEmpty имитируют некорректное поведение
     * findRandomQuestions, а не пустое хранилище, поэтому на счётчик не влияют.
     */
    @Override
    public int getCountOfAvailableQuestions() {
        return questions.size();
    }

    public QuestionView getQuestion (int index){
           return QuestionView.from(questions.get(index));
    }

    public Set<Integer> getAnswer(int questionId){
        return questions.stream().filter(q -> q.id() ==  questionId)
                .findFirst()
                .map(Question::correctAnswerIndexes)
                .orElse(Set.of());
    }
}
