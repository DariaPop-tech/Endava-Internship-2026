package hybrid;

import com.microsoft.playwright.Locator;
import api.model.request.CommentRequest;
import api.model.request.CreateTransactionRequest;
import api.model.request.CreateUserRequest;
import api.model.response.CommentResponse;
import api.model.response.CreateTransactionResponse;
import api.model.response.CreateUserResponse;
import api.model.response.LoginResponse;
import api.model.response.User;
import api.validations.apiResponse.CreateTransactionResponseValidation;
import api.validations.apiResponse.CreateUserResponseValidation;
import api.validations.apiResponse.LoginResponseValidation;
import framework.config.ConfigManager;
import hybrid.base.HybridBaseTest;
import org.junit.jupiter.api.Test;
import ui.pages.HomePage;
import ui.pages.TransactionDetailPage;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TransactionHybridTests extends HybridBaseTest {

    @Test
    void apiCreatedTransactionIsVisibleInBrowser() {
        LoginResponse loginResponse = loginApi.login(
                ConfigManager.get("login.username"),
                ConfigManager.get("login.password"));
        LoginResponseValidation.validateResponse(loginResponse);

        CreateUserRequest receiverRequest = new CreateUserRequest();
        CreateUserResponse receiverCreation = userApi.createUser(receiverRequest);
        CreateUserResponseValidation.validateResponse(receiverCreation);

        User sender = loginResponse.getUser();
        User receiver = receiverCreation.getUser();
        String description = "Hybrid API transaction " + UUID.randomUUID();
        CreateTransactionRequest transactionRequest = new CreateTransactionRequest(
                "payment", "1", description, sender.getId(), receiver.getId());

        CreateTransactionResponse transactionResponse =
                transactionApi.createTransaction(transactionRequest);
        CreateTransactionResponseValidation.validateResponse(
                transactionResponse, 100L, description, sender.getId(), receiver.getId());

        HomePage homePage = new HomePage(context, page, loginResponse);
        String appUrl = ConfigManager.get("base.url");
        if (!appUrl.startsWith("http://") && !appUrl.startsWith("https://")) {
            appUrl = "http://" + appUrl;
        }
        page.navigate(appUrl);
        homePage.init(page);
        homePage.selectMineTab();

        TransactionDetailPage transactionDetailPage = homePage.openTransaction(description);
        assertTrue(transactionDetailPage.isTransactionVisible(),
                "API-created transaction should be visible in the browser");
        assertTrue(transactionDetailPage.hasNote(description),
                "Transaction description should match the API-created transaction");
        assertTrue(transactionDetailPage.hasAmount("$1.00"),
                "Transaction amount should match the API-created transaction");
    }

    @Test
    void apiCreatedCommentIsVisibleInBrowser() {
        LoginResponse loginResponse = loginApi.login(
                ConfigManager.get("login.username"),
                ConfigManager.get("login.password"));
        LoginResponseValidation.validateResponse(loginResponse);

        CreateUserRequest receiverRequest = new CreateUserRequest();
        CreateUserResponse receiverCreation = userApi.createUser(receiverRequest);
        CreateUserResponseValidation.validateResponse(receiverCreation);

        User sender = loginResponse.getUser();
        User receiver = receiverCreation.getUser();
        String description = "Hybrid API comment transaction " + UUID.randomUUID();
        CreateTransactionRequest transactionRequest = new CreateTransactionRequest(
                "payment", "1", description, sender.getId(), receiver.getId());

        CreateTransactionResponse transactionResponse =
                transactionApi.createTransaction(transactionRequest);
        CreateTransactionResponseValidation.validateResponse(
                transactionResponse, 100L, description, sender.getId(), receiver.getId());

        String comment = "API-created comment " + UUID.randomUUID();
        CommentResponse commentResponse = commentApi.addComment(new CommentRequest(
                transactionResponse.getTransaction().getId(), comment));
        assertEquals(200, commentResponse.getStatusCode(),
                "Incorrect API comment status code");

        HomePage homePage = new HomePage(context, page, loginResponse);
        String appUrl = ConfigManager.get("base.url");
        if (!appUrl.startsWith("http://") && !appUrl.startsWith("https://")) {
            appUrl = "http://" + appUrl;
        }
        page.navigate(appUrl);
        homePage.init(page);
        homePage.selectMineTab();

        TransactionDetailPage transactionDetailPage = homePage.openTransaction(description);
        Locator commentItem = page.locator(
                        "[data-test='comments-list'] [data-test^='comment-list-item-']")
                .filter(new Locator.FilterOptions().setHasText(comment));
        commentItem.waitFor();

        assertTrue(transactionDetailPage.isTransactionVisible(),
                "API-created transaction should be visible in the browser");
        assertTrue(transactionDetailPage.hasNote(description),
                "Transaction description should match the API-created transaction");
        assertTrue(transactionDetailPage.hasAmount("$1.00"),
                "Transaction amount should match the API-created transaction");
        assertTrue(transactionDetailPage.hasComment(comment),
                "API-created comment should be visible in the browser");
    }
}
