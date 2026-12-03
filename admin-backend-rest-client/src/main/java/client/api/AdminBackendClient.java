package client.api;


public interface AdminBackendClient {

    /**CRUD operations for users*/
    /**DTO: user: поля из бд юзера
     */

    /**Promote user to admin, implementation of the check in the backend is needed
     * part of update user
     */


    /**CRUD operations for questions
     * Admin can't create or update a question without a right answer, implementation of the check in the backend is needed
     * dto: question: поля из бд вопроса + список вариантов ответов, где один вариант помечен как правильный
     */

    /**security checks for admin operations, only admin can perform these operations,
     * implementation of the check in the backend is needed
     *
     * login and logout operations for admin, implementation of the check in the backend is needed
     * делать logout по времени
     */


}
