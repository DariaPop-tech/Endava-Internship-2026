package api.clients;

import api.model.request.LoginRequest;
import api.model.response.LoginResponse;
import com.microsoft.playwright.APIResponse;
import com.google.gson.Gson;
import framework.apiConfigs.RestClient;

public class LoginApiClient {
    private static final String LOGIN_PATH = "/login";

    private final RestClient restClient;
    private final Gson gson;

    public LoginApiClient(RestClient restClient) {
        this.restClient = restClient;
        this.gson = new Gson();
    }

    public LoginResponse login(String username, String password) {
        return login(new LoginRequest(username, password));
    }

    public LoginResponse login(LoginRequest loginRequest) {
        APIResponse response = restClient.post(LOGIN_PATH, gson.toJson(loginRequest));
        try {
            LoginResponse loginResponse = gson.fromJson(response.text(), LoginResponse.class);
            loginResponse.setConnectSidCookie(response.headers().get("set-cookie"));
            loginResponse.setStatusCode(response.status());
            return loginResponse;
        } finally {
            response.dispose();
        }
    }
}
