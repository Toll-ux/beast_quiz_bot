package best_quizbot.application.port;

import best_quizbot.domain.Question;

import java.time.LocalDateTime;

/**
 * Вопрос вместе с его статусом архивации — то, что видит админ.
 *
 * Доменный {@link Question} признака архивации не хранит: для квиза архивный вопрос
 * просто не существует, фильтрация происходит в запросе выборки. Админу же нужно
 * видеть и архивные вопросы, чтобы их можно было восстановить, поэтому для
 * админского API домен дополняется временем архивации.
 *
 * @param question доменные данные вопроса
 * @param archivedAt время архивации; null, если вопрос активен
 */
public record AdminQuestionView(Question question, LocalDateTime archivedAt) {
}
