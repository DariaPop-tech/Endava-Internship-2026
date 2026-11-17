package api.clients;

import api.model.request.LikeRequest;
import api.model.response.LikeResponse;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.microsoft.playwright.APIResponse;
import framework.apiConfigs.RestClient;

public class LikeApiClient {
    private static final String LIKES_PATH = "/likes/";

    private final RestClient restClient;
    private final Gson gson;

    public LikeApiClient(RestClient restClient) {
        this.restClient = restClient;
        this.gson = new Gson();
    }

    public LikeResponse likeTransaction(LikeRequest request) {
        APIResponse response = restClient.post(
                LIKES_PATH + request.getTransactionId(),
                gson.toJson(request)
        );
        try {
            String responseBody = response.text();
            LikeResponse likeResponse = new LikeResponse();
            likeResponse.setStatusCode(response.status());
            likeResponse.setMessage(responseBody);
            if (responseBody.trim().startsWith("{")) {
                try {
                    JsonObject jsonResponse = JsonParser.parseString(responseBody).getAsJsonObject();
                    if (jsonResponse.has("error") && !jsonResponse.get("error").isJsonNull()) {
                        likeResponse.setError(jsonResponse.get("error").getAsString());
                    }
                } catch (RuntimeException ignored) {
                    // Keep the raw response body available when it is not valid JSON.
                }
            }
            return likeResponse;
        } finally {
            response.dispose();
        }
    }
}
