package client.api;

import client.api.dto.response.*;

import java.util.List;
import java.util.Set;


public interface AdminBackendClient {

    /**CRUD operations for users*/

    //Users
    void createFakeUser(String username, String nickname, int totalScore);

    UserResponse readUser(long telegramId);
    List<UserResponse> readAllUsers();

    void updateUser(
            long telegramId,
            String username,
            String nickname,
            int totalScore,
            boolean isAdmin,
            boolean isUserReal
    );

    void deleteUser(long telegramId);

    /**CRUD operations for questions
     * Admin can't create or update a question without a right answer, implementation of the check in the backend is needed
     * dto: question: поля из бд вопроса + список вариантов ответов, где один вариант помечен как правильный
     */

    // Questions
    void createQuestion(
            String text,
            List<String> answers,
            Set<Integer> correctAnswerIndexes
    );

    QuestionResponse readQuestion(long questionId);
    List<QuestionResponse> readAllQuestions();

    void updateQuestion(
            long questionId,
            String text,
            List<String> answers,
            Set<Integer> correctAnswerIndexes
    );

    void deleteQuestion(long questionId);

    /**security checks for admin operations, only admin can perform these operations,
     * implementation of the check in the backend is needed.
     * Login and logout operations for admin, implementation of the check in the backend is needed
     * делать logout по времени
     */

    // Authentication
    void clearAuthentication();
    void login(long telegramId, String password);
    void setPassword(long telegramId, String password);
    void logout();
    boolean isAuthenticated();

}
