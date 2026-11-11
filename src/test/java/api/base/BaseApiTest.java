package api.base;

import api.clients.LoginApiClient;
import api.clients.BankAccountApiClient;
import api.clients.PublicTransactionApiClient;
import api.clients.NotificationApiClient;
import api.clients.TransactionContactsApiClient;
import api.clients.TransactionApiClient;
import api.clients.UserApiClient;
import api.clients.LogoutApiClient;
import api.clients.LikeApiClient;
import api.clients.CommentApiClient;
import com.microsoft.playwright.APIRequest;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.Playwright;
import framework.apiConfigs.GraphQlClient;
import framework.apiConfigs.RestClient;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

import java.util.Map;

public class BaseApiTest {

    protected static Playwright playwright;
    protected APIRequestContext request;
    protected GraphQlClient graphQl;
    protected RestClient restClient;
    protected LoginApiClient loginApi;
    protected BankAccountApiClient bankAccountApi;
    protected PublicTransactionApiClient publicTransactionApi;
    protected NotificationApiClient notificationApi;
    protected TransactionContactsApiClient transactionContactsApi;
    protected TransactionApiClient transactionApi;
    protected UserApiClient userApi;
    protected LogoutApiClient logoutApi;
    protected LikeApiClient likeApi;
    protected CommentApiClient commentApi;

    @BeforeAll
    static void beforeAll() {
        playwright = Playwright.create();

    }

    @BeforeEach
    public void setup() {
        String baseUrl = System.getenv().getOrDefault(
                "API_BASE_URL", "http://localhost:3001"
        );
        String sessionCookie = System.getenv("SESSION_COOKIE");

        Map<String, String> headers = new java.util.HashMap<>();
        headers.put("Accept", "application/json");
        headers.put("Content-Type", "application/json");

        if (sessionCookie != null && !sessionCookie.isBlank()) {
            headers.put("Cookie", sessionCookie);
        }

        request = playwright.request().newContext(
                new APIRequest.NewContextOptions()
                        .setBaseURL(baseUrl)
                        .setExtraHTTPHeaders(headers)
        );

        graphQl = new GraphQlClient(request);
        restClient = new RestClient(request);
        loginApi = new LoginApiClient(restClient);
        bankAccountApi = new BankAccountApiClient(graphQl);
        publicTransactionApi = new PublicTransactionApiClient(restClient);
        notificationApi = new NotificationApiClient(restClient);
        transactionContactsApi = new TransactionContactsApiClient(restClient);
        transactionApi = new TransactionApiClient(restClient);
        userApi = new UserApiClient(restClient);
        logoutApi = new LogoutApiClient(restClient);
        likeApi = new LikeApiClient(restClient);
        commentApi = new CommentApiClient(restClient);
    }

    @AfterEach
    public void tearDown() {
        if (request != null) request.dispose();
    }

    @AfterAll
    static void afterAll() {
        if (playwright != null) playwright.close();
    }
}
