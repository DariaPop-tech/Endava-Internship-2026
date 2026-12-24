package bdd.context;

import api.base.BaseApiTest;
import api.model.request.CreateTransactionRequest;
import api.model.request.CreateBankAccountRequest;
import api.model.request.CreateUserRequest;
import api.model.request.CommentRequest;
import api.model.request.LikeRequest;
import api.model.request.UpdateUserRequest;
import api.model.response.CreateBankAccountResponse;
import api.model.response.DeleteBankAccountResponse;
import api.model.response.CreateTransactionResponse;
import api.model.response.GetTransactionResponse;
import api.model.response.CreateUserResponse;
import api.model.response.CommentResponse;
import api.model.response.LikeResponse;
import api.model.response.ListBankAccountResponse;
import api.model.response.LoginResponse;
import api.model.response.NotificationsResponse;
import com.microsoft.playwright.APIRequest;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;
import framework.sqlDatabase.support.DualDatabase;

import java.util.Map;

public class ApiBdd extends BaseApiTest {

    private LoginResponse loginResponse;
    private ListBankAccountResponse listBankAccountResponse;
    private DualDatabase database;
    private APIRequestContext anonymousRequest;

    public void start() {
        setup();   // from BaseApiTest
    }

    public void stop() {
        try {
            if (anonymousRequest != null) {
                anonymousRequest.dispose();
                anonymousRequest = null;
            }
        } finally {
            tearDown();
        }
    }

    public void startDatabase() {
        database = new DualDatabase();
    }

    public void stopDatabase() {
        if (database != null) {
            database.close();
            database = null;
        }
    }

    public DualDatabase getDatabase() {
        return database;
    }

    public LoginResponse getLoginResponse() {
        return loginResponse;
    }

    public void setLoginResponse(LoginResponse loginResponse) {
        this.loginResponse = loginResponse;
    }

    public ListBankAccountResponse getListBankAccountResponse() {
        return listBankAccountResponse;
    }

    public void setListBankAccountResponse(ListBankAccountResponse listBankAccountResponse) {
        this.listBankAccountResponse = listBankAccountResponse;
    }

    public LoginResponse login(String username, String password) {
        return loginApi.login(username, password);
    }

    public ListBankAccountResponse listBankAccounts() {
        return bankAccountApi.listBankAccounts();
    }

    public CreateUserResponse createUser(long balance) {
        return userApi.createUser(new CreateUserRequest(balance));
    }

    public CreateUserResponse createUser(CreateUserRequest request) {
        return userApi.createUser(request);
    }

    public int updateUserBalance(String userId, long balance) {
        return userApi.updateUserBalance(userId, balance);
    }

    public CommentResponse addComment(CommentRequest request) {
        return commentApi.addComment(request);
    }

    public LikeResponse likeTransaction(LikeRequest request) {
        return likeApi.likeTransaction(request);
    }

    public NotificationsResponse getNotifications() {
        return notificationApi.getNotifications();
    }

    public int updateTransactionRequestStatus(String transactionId, String requestStatus) {
        return transactionApi.updateTransactionRequestStatus(transactionId, requestStatus);
    }

    public CreateTransactionResponse createTransaction(
            String transactionType, String amount, String description, String senderId, String receiverId) {
        return transactionApi.createTransaction(
                new CreateTransactionRequest(transactionType, amount, description, senderId, receiverId));
    }

    public CreateTransactionResponse createTransaction(CreateTransactionRequest request) {
        return transactionApi.createTransaction(request);
    }

    public GetTransactionResponse getTransaction(String transactionId) {
        return transactionApi.getTransaction(transactionId);
    }

    public int updateUser(UpdateUserRequest request) {
        return userApi.updateUserWithStatus(request);
    }

    public APIResponse patch(String path, String json) {
        return restClient.patch(path, json);
    }

    public APIResponse post(String path, String json) {
        return restClient.post(path, json);
    }

    public APIResponse delete(String path) {
        return restClient.delete(path);
    }

    public APIResponse get(String path) {
        return restClient.get(path);
    }

    public CreateBankAccountResponse createBankAccount(CreateBankAccountRequest request) {
        return bankAccountApi.createBankAccount(request);
    }

    public DeleteBankAccountResponse deleteBankAccount(String id) {
        return bankAccountApi.deleteBankAccount(id);
    }

    public APIResponse anonymousGet(String path) {
        return anonymousRequest().get(path);
    }

    public APIResponse anonymousPost(String path, String json) {
        return anonymousRequest().post(path, RequestOptions.create().setData(json));
    }

    private APIRequestContext anonymousRequest() {
        if (anonymousRequest == null) {
            anonymousRequest = playwright.request().newContext(
                    new APIRequest.NewContextOptions()
                            .setBaseURL(System.getenv().getOrDefault(
                                    "API_BASE_URL", "http://localhost:3001"))
                            .setExtraHTTPHeaders(Map.of(
                                    "Accept", "application/json",
                                    "Content-Type", "application/json")));
        }
        return anonymousRequest;
    }
}