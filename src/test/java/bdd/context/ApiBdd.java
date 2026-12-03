package bdd.context;

import api.base.BaseApiTest;
import api.model.request.CreateTransactionRequest;
import api.model.request.CreateBankAccountRequest;
import api.model.request.CreateUserRequest;
import api.model.request.UpdateUserRequest;
import api.model.response.CreateBankAccountResponse;
import api.model.response.CreateTransactionResponse;
import api.model.response.CreateUserResponse;
import api.model.response.ListBankAccountResponse;
import api.model.response.LoginResponse;
import com.microsoft.playwright.APIResponse;
import framework.sqlDatabase.support.DualDatabase;

public class ApiBdd extends BaseApiTest {

    private LoginResponse loginResponse;
    private ListBankAccountResponse listBankAccountResponse;
    private DualDatabase database;

    public void start() {
        setup();   // from BaseApiTest
    }

    public void stop() {
        tearDown(); // from BaseApiTest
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

    public CreateTransactionResponse createTransaction(
            String transactionType, String amount, String description, String senderId, String receiverId) {
        return transactionApi.createTransaction(
                new CreateTransactionRequest(transactionType, amount, description, senderId, receiverId));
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

    public CreateBankAccountResponse createBankAccount(CreateBankAccountRequest request) {
        return bankAccountApi.createBankAccount(request);
    }
}