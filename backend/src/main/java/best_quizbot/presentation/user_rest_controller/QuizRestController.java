package best_quizbot.presentation.user_rest_controller;


import best_quizbot.application.*;
import best_quizbot.application.port.QuestionRepository;
import best_quizbot.application.port.QuizRepository;
import best_quizbot.application.port.UserRepository;
import best_quizbot.presentation.user_rest_controller.dto.request.AbortQuizRequest;
import best_quizbot.presentation.user_rest_controller.dto.request.AnswerQuestionRequest;
import best_quizbot.presentation.user_rest_controller.dto.request.FinishQuizRequest;
import best_quizbot.presentation.user_rest_controller.dto.request.StartQuizRequest;
import best_quizbot.presentation.user_rest_controller.dto.response.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

import java.time.Clock;
import java.util.List;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api")
public class QuizRestController {

    private final QuizApplicationService QAS;

    /// Инициализация перегрузка Quiz Application Service
    @Autowired
    QuizRestController(QuizApplicationService QAS){
        this.QAS = QAS;
    }

    /// Инициализация перегрузка Quiz Application Service
    public QuizRestController(QuestionRepository questionRepository,
                              QuizRepository quizRepository,
                              UserRepository userRepository,
                              Clock clock){
        QAS = new QuizApplicationService(
                questionRepository,
                quizRepository,
                userRepository,
                clock);
    }


    /** /start - POST запрос
     *
     * @param request - StartQuizRequest
     *                {"telegramId": 12345, "questionCount": 2}
     *
     * @return response - ResponseEntity<StartQuizResponse>
     *     {"newQuizCreated": true}
     *     @throws IllegalArgumentException при нарушении входных ограничений
     *                                   или ошибках работы репозиториев
     * @throws NullPointerException при ошибках обработки данных зависимостей
     * @throws IllegalStateException при нарушении бизнес-ограничений
     *                               или некорректном состоянии зависимостей
     * @throws NoSuchElementException при ошибках работы репозиториев
     */
    @PostMapping("/start")
    public ResponseEntity<StartQuizResponse> start(@RequestBody StartQuizRequest request){
        boolean success;

        /// try catch для возможных ошибок, важно, что кроме IllegalArgumentException и IllegalStateException он не должен обрабатывать
        try {
            /// обработка QAS.start
            success = QAS.start(
                    request.telegramId(),
                    request.questionCount());
        } catch (IllegalArgumentException | IllegalStateException e) {
            /// исключение - всегда 400 (badRequest)
            return ResponseEntity.badRequest().build();
        }
        /// если catch не сработал, то 200 (ok) + json
        return ResponseEntity.ok(new StartQuizResponse(success));
    }

    /** /abort - POST запрос
     *
     * @param request - AbortQuizRequest
     *               {"telegramId": 12345}
     *
     * @return response - ResponseEntity<AbortQuizResponse>
     *     {"sessionId": 2, "quizScore": 40, "userTotalScore": 50}
     *
     * @throws IllegalArgumentException при нарушении входных ограничений
     *                                   или ошибках обработки данных репозитория
     * @throws IllegalStateException при нарушении бизнес-ограничений
     *                               или некорректном состоянии квиза
     * @throws NullPointerException при ошибках работы зависимостей
     * @throws NoSuchElementException при отсутствии необходимых данных
     */
    @PostMapping("/abort")
    public ResponseEntity<AbortQuizResponse> abort(@RequestBody AbortQuizRequest request){
        FinishQuizResult abortResult;

        /// try catch для возможных ошибок, важно, что кроме IllegalArgumentException и IllegalStateException он не должен обрабатывать
        try {
            /// обработка QAS.abort
            abortResult = QAS.abort(request.telegramId());
        } catch (IllegalArgumentException | IllegalStateException e) {
            /// исключение - всегда 400 (badRequest)
            return ResponseEntity.badRequest().build();
        }
        /// переупаковываем данные
        AbortQuizResponse response = new AbortQuizResponse(
                abortResult.sessionId(),
                abortResult.quizScore(),
                abortResult.userTotalScore());
        /// если catch не сработал, то 200 (ok) + json
        return ResponseEntity.ok(response);
    }

    /** /finish - POST запрос
     *
     * @param request - FinishQuizRequest
     *                {"telegramId": 12345}
     *
     * @return response - ResponseEntity<FinishQuizResponse>
     *     {"sessionId": 3, "quizScore": 44, "userTotalScore": 34}
     *
     *@throws IllegalArgumentException при нарушении входных ограничений
     *                                   или ошибках обработки данных репозитория
     * @throws IllegalStateException при нарушении бизнес-ограничений
     *                               или некорректном состоянии квиза
     * @throws NullPointerException при ошибках работы зависимостей
     * @throws NoSuchElementException при отсутствии необходимых данных
     */
    @PostMapping("/finish")
    public ResponseEntity<FinishQuizResponse> finish(@RequestBody FinishQuizRequest request){
        FinishQuizResult finishResult;
        /// try catch для возможных ошибок, важно, что кроме IllegalArgumentException и IllegalStateException он не должен обрабатывать
        try {
            finishResult = QAS.finish(request.telegramId());
        } catch (IllegalArgumentException | IllegalStateException e) {
            /// исключение - всегда 400 (badRequest)
            return ResponseEntity.badRequest().build();
        }
        /// переупаковываем данные
        FinishQuizResponse response = new FinishQuizResponse(
                finishResult.sessionId(),
                finishResult.quizScore(),
                finishResult.userTotalScore());
        /// если catch не сработал, то 200 (ok) + json
        return ResponseEntity.ok(response);
    }

    /** \answer - POST запрос
     *
     * @param request - AnswerQuestionRequest
     *                {	"telegramId": 12345, "questionId": 2, "chosen": [ 1, 2, 3] }
     *
     * @return response - ResponseEntity<AnswerQuestionResponse>
     *     {"correct": true, "correctAnswers": [1, 3, 4], "currentScore": 44, "finished": true}
     *@throws IllegalArgumentException при нарушении входных ограничений
     * @throws NullPointerException при некорректных входных данных
     * @throws IllegalStateException при нарушении бизнес-ограничений
     * @throws IndexOutOfBoundsException при некорректном обращении к спискам
     * @throws NoSuchElementException при ошибках работы репозитория
     */
    @PostMapping("/answer")
    public ResponseEntity<AnswerQuestionResponse> answer(@RequestBody AnswerQuestionRequest request){
        AnswerQuestionResult ansResult;
        /// try catch для возможных ошибок, важно, что кроме IllegalArgumentException и IllegalStateException он не должен обрабатывать
        try {
            ansResult = QAS.answer(
                    request.telegramId(),
                    request.questionId(),
                    request.chosen());
        } catch (IllegalArgumentException | IllegalStateException e) {
            /// исключение - всегда 400 (badRequest)
            return ResponseEntity.badRequest().build();
        }
        /// переупаковываем данные
        AnswerQuestionResponse response = new AnswerQuestionResponse(
                ansResult.correct(),
                ansResult.correctAnswers(),
                ansResult.currentScore(),
                ansResult.finished());
        /// если catch не сработал, то 200 (ok) + json
        return ResponseEntity.ok(response);
    }

    /** current_question - GET запрос
     *
     * @param telegramId
     *                {  "telegramId": 12345}
     *
     * @return - ResponseEntity<GetCurrentQuestionViewResponse>
     *     {  "questionId": 2, "text": "Какой бог был богом грома в скандинавской мифологии?",
     * 	        "answers": ["Один", "Тор", "Локи", "Фрейя"]
     * 	    }
     * @throws IllegalArgumentException при нарушении входных ограничений
     * @throws IllegalStateException при нарушении бизнес-ограничений
     *                               или отсутствии необходимой активной сессии
     */
    @GetMapping("/current_question")
    public ResponseEntity<GetCurrentQuestionViewResponse> presentQuestion(@RequestParam("telegramId") long telegramId){
        QuestionView currentQuestion;
        /// try catch для возможных ошибок, важно, что кроме IllegalArgumentException и IllegalStateException он не должен обрабатывать
        try {
            currentQuestion = QAS.presentQuestion(telegramId);
        } catch (IllegalArgumentException | IllegalStateException e) {
            /// исключение - всегда 400 (badRequest)
            return ResponseEntity.badRequest().build();
        }
        /// переупаковываем данные
        GetCurrentQuestionViewResponse response = new GetCurrentQuestionViewResponse(
                currentQuestion.questionId(),
                currentQuestion.text(),
                currentQuestion.answers());
        /// если catch не сработал, то 200 (ok) + json
        return ResponseEntity.ok(response);
    }

    /** leaderboard - GET запрос
     *
     * @param telegramId - {  "telegramId": 12345}
     *
     * @return response - ResponseEntity<GetLeaderboardResponse>
     *     { "leaderboard": [
     * 	    { "place": 1, "score": 120,"nickname": "Alice" }, ... ]}
     *
     * @throws IllegalArgumentException при нарушении входных ограничений
     * @throws IllegalStateException при отсутствии необходимых данных лидерборда
     * @throws NullPointerException при ошибках обработки данных репозитория
     */
    @GetMapping("/leaderboard")
    public ResponseEntity<GetLeaderboardResponse> leaderboard(@RequestParam("telegramId") long telegramId){
        List<LeaderboardEntry> leaderboard;
        /// try catch для возможных ошибок, важно, что кроме IllegalArgumentException и IllegalStateException он не должен обрабатывать
        try {
            leaderboard = QAS.getLeaderBoard(telegramId);
        } catch (IllegalArgumentException | IllegalStateException e) {
            /// исключение - всегда 400 (badRequest)
            return ResponseEntity.badRequest().build();
        }
        /// переупаковываем данные
        GetLeaderboardResponse response = new GetLeaderboardResponse(leaderboard.stream()
                .map(player -> new LeaderboardResponseEntry(
                        player.place(),
                        player.score(),
                        player.nickname()))
                .toList()
        );
        /// если catch не сработал, то 200 (ok) + json
        return ResponseEntity.ok(response);
    }

}
