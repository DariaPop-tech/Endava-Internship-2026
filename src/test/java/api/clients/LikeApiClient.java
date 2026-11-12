package api.clients;

import api.model.request.LikeRequest;
import api.model.response.LikeResponse;
import com.google.gson.Gson;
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
            LikeResponse likeResponse = new LikeResponse();
            likeResponse.setStatusCode(response.status());
            likeResponse.setMessage(response.text());
            return likeResponse;
        } finally {
            response.dispose();
        }
    }
}
