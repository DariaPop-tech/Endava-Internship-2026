package bdd.context;

import api.base.BaseApiTest;
import api.model.response.ListBankAccountResponse;
import api.model.response.LoginResponse;

public class ApiBdd extends BaseApiTest {

    private LoginResponse loginResponse;
    private ListBankAccountResponse listBankAccountResponse;

    public void start() {
        setup();   // from BaseApiTest
    }

    public void stop() {
        tearDown(); // from BaseApiTest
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
}