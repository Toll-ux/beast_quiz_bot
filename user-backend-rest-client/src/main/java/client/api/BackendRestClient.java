package client.api;


import client.api.dto.request.*;
import client.api.dto.response.*;
import org.springframework.http.MediaType;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.client.RestClientResponseException;

import java.io.IOException;
import java.util.function.Supplier;

import java.util.Set;


public class BackendRestClient implements QuizBackendClient
{
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    /// Конструктор BackendRestClient, принимает на вход базовый URL-адрес
    public BackendRestClient(String baseUrl)
    {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();

        this.objectMapper = new ObjectMapper();
    }

    private <T> T executeRequest(Supplier<T> request) {
        try {
            return request.get();

        } catch (RestClientResponseException e) {
            ErrorResponse errorResponse;

            try {
                errorResponse = objectMapper.readValue(
                        e.getResponseBodyAsByteArray(),
                        ErrorResponse.class
                );
            } catch (IOException | RuntimeException parseException) {
                errorResponse = new ErrorResponse(
                        "HTTP_ERROR",
                        "Backend returned an HTTP error"
                );
            }

            throw new BackendApiException(
                    e.getStatusCode(),
                    errorResponse.code(),
                    errorResponse.message()
            );

        } catch (ResourceAccessException e) {
            throw new BackendUnavailableException(
                    "Backend is unavailable",
                    e
            );
        }
    }

    /**
     * Отправляет POST-запрос на backend, чтобы начать квиз юзера
     *
     * @param telegramId телеграм ИД юзера
     * @param questionCount количество вопросов в новом кваизе
     * @return StartQuizResponse, содержащий информацию об успешном начале квиза
     */
    @Override
    public StartQuizResponse startQuiz(long telegramId, int questionCount) {

        StartQuizRequest request =
                new StartQuizRequest(telegramId, questionCount);

        return executeRequest(() ->
                restClient.post()
                        .uri("/api/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(request)
                        .retrieve()
                        .body(StartQuizResponse.class)
        );
    }


    /**
     * Отправляет POST-запрос на backend, содержащий ответы юзера на текущий вопрос квиза
     *
     * @param telegramId - телеграм ИД юзера
     * @param questionId - ожидаемый идентификатор вопроса
     * @param chosen - выбранные варианты ответов
     * @return AnswerQuestionResponse, содержащий инфо об успехе/неудаче юзера в ответе
     * и правильные варианты на отвеченный вопрос
     */
    @Override
    public AnswerQuestionResponse answerQuestion(long telegramId, int questionId, Set<Integer> chosen) {

        AnswerQuestionRequest request =
                new AnswerQuestionRequest(telegramId, questionId, chosen);

        return executeRequest(() ->
                restClient.post()
                        .uri("/api/answer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(request)
                        .retrieve()
                        .body(AnswerQuestionResponse.class)
        );
    }

    /**
     * Отправляет GET-запрос на backend с целью получить обзор следующего вопроса
     *
     * @param telegramId - телеграм ИД юзера
     * @return GetCurrentQuestionViewResponse, содержащий информацию о следующем вопросе (обзор вопроса)
     */
    @Override
    public GetCurrentQuestionViewResponse getCurrentQuestion(long telegramId) {

        return executeRequest(() ->
                restClient.get()
                        .uri(uriBuilder -> uriBuilder
                                .path("/api/current_question")
                                .queryParam("telegramId", telegramId)
                                .build())
                        .retrieve()
                        .body(GetCurrentQuestionViewResponse.class)
        );
    }

    /**
     * Отправляет POST-запрос, требующий срочного (или аварийного) завершения квиза
     *
     * @param telegramId - телеграм ИД юзера
     * @return AbortQuizResponse, содержащий информацию о квизе - счет за квиз, обновленный счет юзера после квиза
     */
    @Override
    public AbortQuizResponse abortQuiz(long telegramId) {

        AbortQuizRequest request =
                new AbortQuizRequest(telegramId);

        return executeRequest(() ->
                restClient.post()
                        .uri("/api/abort")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(request)
                        .retrieve()
                        .body(AbortQuizResponse.class)
        );
    }

    /**
     * Отправляет POST-запрос, требующий планового завершения квиза
     *
     * @param telegramId - телеграм ИД юзера
     * @return FinishQuizResponse, содержащий информацию о квизе - счет за квиз, обновленный счет юзера после квиза
     */
    @Override
    public FinishQuizResponse finishQuiz(long telegramId) {

        FinishQuizRequest request =
                new FinishQuizRequest(telegramId);

        return executeRequest(() ->
                restClient.post()
                        .uri("/api/finish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(request)
                        .retrieve()
                        .body(FinishQuizResponse.class)
        );
    }

    /**
     * Отправляет GET-запрос на backend с целью получения информации из таблицы лидеров
     *
     * @param telegramId - телеграм ИД юзера
     * @return GetLeaderboardResponse с информацией из таблицы лидеров (топ юзеров + положение юзера в таблице лидеров)
     */
    @Override
    public GetLeaderboardResponse getLeaderboard(long telegramId) {

        return executeRequest(() ->
                restClient.get()
                        .uri(uriBuilder -> uriBuilder
                                .path("/api/leaderboard")
                                .queryParam("telegramId", telegramId)
                                .build())
                        .retrieve()
                        .body(GetLeaderboardResponse.class)
        );
    }


    /**
     * Отправляет GET-запрос на backend для получения количества доступных вопросов.
     *
     * @return AvailableQuestionCount, содержащий количество доступных вопросов
     * @throws BackendApiException если backend вернул HTTP-ответ с ошибочным статусом
     * @throws BackendUnavailableException если backend недоступен или произошла сетевая ошибка
     */
    @Override
    public AvailableQuestionCount getQuestionCount() {
        return executeRequest(() ->
                restClient.get()
                        .uri("/api/question-count")
                        .retrieve()
                        .body(AvailableQuestionCount.class)
        );
    }
}
