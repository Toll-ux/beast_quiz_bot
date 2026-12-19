package best_quizbot.application.user;

import best_quizbot.application.port.QuizRepository;
import best_quizbot.application.user.dto.AnswerQuestionResult;
import best_quizbot.application.user.dto.QuizSession;
import best_quizbot.domain.AnswerResult;
import best_quizbot.domain.Question;
import best_quizbot.domain.Quiz;

import java.util.NoSuchElementException;
import java.util.Set;

/**
 * 
 * AnswerQuestion - класс, в котором осуществляется проверка ответа клиента на корректность
 */

public class AnswerQuestion
{   /* Интерфейс репозитория, в котором хранятся данные о квизах*/
    private final QuizRepository quizRepository;
    /* Конструктор, создает объект AnswerQuestion с конкретным интерфейсом репозитория квизов*/
    public AnswerQuestion(QuizRepository quizRepository)
    {
        this.quizRepository = quizRepository;
    }
    /**
     * execute — закрепляет и проверяет ответ клиента на текущий вопрос
     * активной квиз-сессии.
     *
     * @param telegramId идентификатор пользователя Telegram
     * @param questionId идентификатор вопроса
     * @param selectedAnswers множество выбранных ответов
     * @return результат проверки ответа, правильные ответы, текущий счёт
     *         и признак завершения квиза
     *
     * @throws IllegalArgumentException при нарушении входных ограничений
     * @throws NullPointerException при некорректных входных данных
     * @throws IllegalStateException при нарушении бизнес-ограничений
     * @throws IndexOutOfBoundsException при некорректном обращении к спискам
     * @throws NoSuchElementException при ошибках работы с репозиторием
     */
    public AnswerQuestionResult execute(long telegramId, int questionId, Set<Integer> selectedAnswers)
    {
        if (telegramId <= 0)
            throw new IllegalArgumentException("Telegram id must be positive");

        if (questionId <= 0)
            throw new IllegalArgumentException("Question id must be positive");

        if (selectedAnswers == null)
            throw new NullPointerException(
                    "Selected answers can not be null"
            );
        if (selectedAnswers.isEmpty())
            throw new IllegalArgumentException(
                    "Selected answers must not be Empty"
            );
        /* Ищем текущую сессию */
        QuizSession session = quizRepository.findQuizSessionByTelegramId(telegramId)
            .orElseThrow( () -> new IllegalStateException("No active quiz for user with tg id: " + telegramId) );

        /* Берем квиз из текущей сессии */
        Quiz quiz = session.quiz();

        /* Берем текущий вопрос из квиза */
        Question currentQuestion = quiz.getQuestions().get(quiz.getCurrentQuestionIndex());

        /* Сравниваем переданный questionId с id текущего вопроса в квизе */
        if (currentQuestion.id() != questionId)
        {   /* Исключение, если id не совпадают */
            throw new IllegalStateException( "Answered the wrong question. Expected " + currentQuestion.id() 
            + ", got " + questionId );
        }

        /* Закрепляем ответ юзера (передаем ответ) */
        AnswerResult answerResult = quiz.submitAnswer(selectedAnswers);

        /* Создаем булеву переменную завершен ли квиз */
        boolean finished = false;

        /* Смотрим, был ли текущий вопрос последним */
        int nextIndex = quiz.getCurrentQuestionIndex() + 1;
        if ((nextIndex >= quiz.getQuestions().size()) || (nextIndex < quiz.getCurrentQuestionIndex())) //На случай оверфлоу - закрываем квиз
        {
            finished = true;
        } else {
            quiz.nextQuestion();
        }

        /* Обновляем состояние сессии юзера */
        quizRepository.updateQuizSession(session);

        return new AnswerQuestionResult(
            answerResult.correct(),
            answerResult.correctAnswers(),
            quiz.getScore(),
            finished
        );
    }
}