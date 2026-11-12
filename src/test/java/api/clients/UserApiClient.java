package api.clients;

import api.model.request.CreateUserRequest;
import api.model.request.UpdateUserBalanceRequest;
import api.model.request.UpdateUserRequest;
import api.model.response.CreateUserResponse;
import api.model.response.UsersResponse;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.microsoft.playwright.APIResponse;
import framework.apiConfigs.RestClient;

public class UserApiClient {
    private static final String USERS_COLLECTION_PATH = "/users";

    private final RestClient restClient;
    private final Gson gson;

    public UserApiClient(RestClient restClient) {
        this.restClient = restClient;
        this.gson = new Gson();
    }

    public UsersResponse getUsers() {
        APIResponse response = restClient.get(USERS_COLLECTION_PATH);
        try {
            return gson.fromJson(response.text(), UsersResponse.class);
        } finally {
            response.dispose();
        }
    }

    public CreateUserResponse createUser(CreateUserRequest request) {
        APIResponse response = restClient.post(USERS_COLLECTION_PATH, gson.toJson(request));
        try {
            CreateUserResponse createUserResponse =
                    gson.fromJson(response.text(), CreateUserResponse.class);
            createUserResponse.setStatusCode(response.status());
            return createUserResponse;
        } finally {
            response.dispose();
        }
    }

    public JsonElement updateUser(UpdateUserRequest request) {
        APIResponse response = restClient.patch(
                USERS_COLLECTION_PATH + "/" + request.getId(),
                gson.toJson(request)
        );
        try {
            return gson.fromJson(response.text(), JsonElement.class);
        } finally {
            response.dispose();
        }
    }

    public int updateUserWithStatus(UpdateUserRequest request) {
        APIResponse response = restClient.patch(
                USERS_COLLECTION_PATH + "/" + request.getId(),
                gson.toJson(request)
        );
        try {
            return response.status();
        } finally {
            response.dispose();
        }
    }

    public int updateUserBalance(String userId, long balance) {
        UpdateUserBalanceRequest request = new UpdateUserBalanceRequest(balance);
        APIResponse response = restClient.patch(
                USERS_COLLECTION_PATH + "/" + userId,
                gson.toJson(request)
        );
        try {
            return response.status();
        } finally {
            response.dispose();
        }
    }

}
