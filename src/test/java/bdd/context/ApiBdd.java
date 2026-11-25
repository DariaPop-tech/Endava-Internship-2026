package bdd.context;

import api.base.BaseApiTest;
import api.model.response.LoginResponse;

public class ApiBdd extends BaseApiTest {

    private LoginResponse loginResponse;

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

    public LoginResponse login(String username, String password) {
        return loginApi.login(username, password);
    }
}