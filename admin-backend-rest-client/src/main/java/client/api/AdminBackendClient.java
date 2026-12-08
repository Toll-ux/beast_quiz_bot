package client.api;

import client.api.dto.response.*;
import org.springframework.web.client.HttpClientErrorException;

import java.util.List;
import java.util.Set;


public interface AdminBackendClient {

    /**CRUD operations for users*/
    /**DTO: user: поля из бд юзера
     */

    void createFakeUser(String username, String nickname, int totalScore) throws HttpClientErrorException;
    void createRealUser(long telegramId, String username, String nickname, int totalScore, boolean isAdmin)
            throws HttpClientErrorException; //isUserReal всегда true
    UserResponse readUser(long telegramId) throws HttpClientErrorException;
    void updateUser(long telegramId, String username, String nickname, int totalScore, boolean isAdmin) throws HttpClientErrorException;
    void deleteUser(long telegramId) throws HttpClientErrorException;


    /**Promote user to admin, implementation of the check in the backend is needed
     * part of update user
     */


    /**CRUD operations for questions
     * Admin can't create or update a question without a right answer, implementation of the check in the backend is needed
     * dto: question: поля из бд вопроса + список вариантов ответов, где один вариант помечен как правильный
     */

    void createQuestion(String text, List<String> answers, Set<Integer> correctAnswerIndexes) throws HttpClientErrorException;
    QuestionResponse readQuestion(long questionId) throws HttpClientErrorException;
    void updateQuestion(long questionId, String text, List<String> answers, Set<Integer> correctAnswerIndexes)
            throws HttpClientErrorException;
    void deleteQuestion(long questionId) throws HttpClientErrorException;

    /**security checks for admin operations, only admin can perform these operations,
     * implementation of the check in the backend is needed
     *
     * login and logout operations for admin, implementation of the check in the backend is needed
     * делать logout по времени
     */

    /* TODO: Security checks */

}
