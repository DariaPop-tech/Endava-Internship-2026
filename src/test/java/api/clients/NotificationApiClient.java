package api.clients;

import api.model.response.NotificationsResponse;
import com.google.gson.Gson;
import com.microsoft.playwright.APIResponse;
import framework.apiConfigs.RestClient;

public class NotificationApiClient {
    private static final String NOTIFICATIONS_PATH = "/notifications";

    private final RestClient restClient;
    private final Gson gson;

    public NotificationApiClient(RestClient restClient) {
        this.restClient = restClient;
        this.gson = new Gson();
    }

    public NotificationsResponse getNotifications() {
        APIResponse response = restClient.get(NOTIFICATIONS_PATH);
        try {
            NotificationsResponse notificationsResponse =
                    gson.fromJson(response.text(), NotificationsResponse.class);
            notificationsResponse.setStatusCode(response.status());
            return notificationsResponse;
        } finally {
            response.dispose();
        }
    }
}
