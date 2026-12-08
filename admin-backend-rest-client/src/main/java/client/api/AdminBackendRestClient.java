package client.api;

import client.api.dto.request.*;
import client.api.dto.response.*;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Set;


public class AdminBackendRestClient implements AdminBackendClient {

    private final RestClient restClient;

    public AdminBackendRestClient(String baseUrl)
    {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    /* CRUD for users */


    /** POST запрос на создание нового фейкового юзера
     *
     * @param username - имя фейкового юзера
     * @param nickname - ник фейкового юзера
     * @throws HttpClientErrorException если создается реальный юзер вместо фейкового и если соединения с ДБ нет.
     */
    @Override
    public void createFakeUser(String username, String nickname, int totalScore) throws HttpClientErrorException {
        CreateFakeUserRequest request = new CreateFakeUserRequest(username, nickname, totalScore);


    }

    @Override
    public void createRealUser(long telegramId, String username, String nickname, int totalScore, boolean isAdmin) throws HttpClientErrorException {

    }

    @Override
    public UserResponse readUser(long telegramId) throws HttpClientErrorException {
        return null;
    }

    @Override
    public void updateUser(long telegramId, String username, String nickname, int totalScore, boolean isAdmin) throws HttpClientErrorException {

    }

    @Override
    public void deleteUser(long telegramId) throws HttpClientErrorException {

    }

    /* CRUD for questions */

    @Override
    public void createQuestion(String text, List<String> answers, Set<Integer> correctAnswerIndexes) throws HttpClientErrorException {

    }

    @Override
    public QuestionResponse readQuestion(long questionId) throws HttpClientErrorException {
        return null;
    }

    @Override
    public void updateQuestion(long questionId, String text, List<String> answers, Set<Integer> correctAnswerIndexes) throws HttpClientErrorException {

    }

    @Override
    public void deleteQuestion(long questionId) throws HttpClientErrorException {

    }
}
