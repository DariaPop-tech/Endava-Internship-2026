package api.clients;

import api.model.request.CommentRequest;
import api.model.response.CommentResponse;
import com.google.gson.Gson;
import com.microsoft.playwright.APIResponse;
import framework.apiConfigs.RestClient;

public class CommentApiClient {
    private static final String COMMENTS_PATH = "/comments/";

    private final RestClient restClient;
    private final Gson gson;

    public CommentApiClient(RestClient restClient) {
        this.restClient = restClient;
        this.gson = new Gson();
    }

    public CommentResponse addComment(CommentRequest request) {
        APIResponse response = restClient.post(
                COMMENTS_PATH + request.getTransactionId(),
                gson.toJson(request)
        );
        try {
            CommentResponse commentResponse = new CommentResponse();
            commentResponse.setStatusCode(response.status());
            commentResponse.setMessage(response.text());
            return commentResponse;
        } finally {
            response.dispose();
        }
    }
}
