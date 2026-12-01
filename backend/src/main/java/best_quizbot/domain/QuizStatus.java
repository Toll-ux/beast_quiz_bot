package best_quizbot.domain;

/**<h6>Класс отвечает за статус квиза</h6>
 * <h7>Это защита от начала квиза после того как он закончен и отправки ответа в рандомный момент и тп.</h7>
 * Порядок только такой:
 *  <ul>
 *     <li>NOT_STARTED -> IN_PROGRESS</li>
 *     <li>IN_PROGRESS -> FINISHED</li>
 *  <ul>
 *  Статус прервано добавлен
 */
public enum QuizStatus {
    NOT_STARTED,
    IN_PROGRESS,
    FINISHED,
    ABORTED
}
