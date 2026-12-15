package bdd.steps;

import api.model.request.CommentRequest;
import api.model.request.CreateTransactionRequest;
import api.model.request.CreateUserRequest;
import api.model.request.LikeRequest;
import api.model.response.CommentResponse;
import api.model.response.CreateTransactionResponse;
import api.model.response.CreateUserResponse;
import api.model.response.LoginResponse;
import api.model.response.NotificationsResponse;
import bdd.hooks.CucumberHooks;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class ApiTransactionSteps {

    private CreateUserRequest senderRequest;
    private CreateUserRequest receiverRequest;
    private CreateUserResponse senderCreation;
    private CreateUserResponse receiverCreation;
    private CreateTransactionResponse transactionResponse;
    private final List<CreateTransactionResponse> transactionResponses = new ArrayList<>();
    private final List<Integer> likeStatuses = new ArrayList<>();
    private CommentResponse commentResponse;
    private NotificationsResponse notificationsResponse;
    private int updateStatus;
    private String transactionId;
    private String description;
    private long expectedAmountCents;
    private boolean expectLikes;

    @Given("API sender and receiver accounts with balances {long} and {long}")
    public void apiSenderAndReceiverWithBalances(long senderBalance, long receiverBalance) {
        createAccounts(senderBalance, receiverBalance);
    }

    @Given("an API sender and receiver with balance {long} and {long}")
    public void apiSenderAndReceiverWithBalance(long senderBalance, long receiverBalance) {
        createAccounts(senderBalance, receiverBalance);
    }

    @Given("API requester and payer accounts with balances {long} and {long}")
    public void apiRequesterAndPayerWithBalances(long requesterBalance, long payerBalance) {
        createAccounts(requesterBalance, payerBalance);
    }

    @When("the sender submits a {int} dollar payment")
    public void senderCreatesDollarPayment(int amountInDollars) {
        createPayment(Integer.toString(amountInDollars));
    }

    @When("the requester submits a {int} dollar payment request")
    public void requesterCreatesPaymentRequest(int amountInDollars) {
        login(senderRequest);
        description = "API payment request " + senderRequest.getUsername();
        transactionResponse = CucumberHooks.api.createTransaction(
                "request",
                Integer.toString(amountInDollars),
                description,
                senderCreation.getUser().getId(),
                receiverCreation.getUser().getId());
        assertThat(transactionResponse.getStatusCode()).as("request creation status").isEqualTo(200);
        assertThat(transactionResponse.getTransaction()).as("created request").isNotNull();
        transactionId = transactionResponse.getTransaction().getId();
        assertThat(transactionResponse.getTransaction().getStatus()).isEqualTo("pending");
        assertThat(transactionResponse.getTransaction().getRequestStatus()).isEqualTo("pending");
        assertThat(transactionResponse.getTransaction().getAmount())
                .as("Requested amount in cents")
                .isEqualTo(amountInDollars * 100L);
        assertThat(transactionResponse.getTransaction().getSenderId())
                .as("Requester ID")
                .isEqualTo(senderCreation.getUser().getId());
        assertThat(transactionResponse.getTransaction().getReceiverId())
                .as("Payer ID")
                .isEqualTo(receiverCreation.getUser().getId());
    }

    @And("the receiver logs in and comments on the payment")
    public void receiverLogsInAndComments() {
        commentAs(receiverRequest);
    }

    @And("the {string} logs in and comments on the payment")
    public void participantLogsInAndComments(String role) {
        commentAs("sender".equals(role) ? senderRequest : receiverRequest);
    }

    @And("the receiver logs in and likes the payment")
    public void receiverLogsInAndLikesPayment() {
        login(receiverRequest);
        likeStatuses.add(CucumberHooks.api.likeTransaction(
                LikeRequest.builder().transactionId(transactionId).build()).getStatusCode());
    }

    @And("the receiver logs in and retrieves notifications")
    public void receiverLogsInAndRetrievesNotifications() {
        login(receiverRequest);
        notificationsResponse = CucumberHooks.api.getNotifications();
    }

    @Then("the comment response status is {int}")
    public void commentResponseStatusIs(int expectedStatus) {
        assertThat(commentResponse.getStatusCode())
                .as("Comment response status")
                .isEqualTo(expectedStatus);
    }

    @And("the comment response body is not empty")
    public void commentResponseBodyIsNotEmpty() {
        assertThat(commentResponse.getMessage())
                .as("Comment response body")
                .isNotBlank();
    }

    @Then("the like response status is {int}")
    public void likeResponseStatusIs(int expectedStatus) {
        assertThat(likeStatuses).as("Like response statuses").contains(expectedStatus);
    }

    @Then("the notifications response status is {int}")
    public void notificationsResponseStatusIs(int expectedStatus) {
        assertThat(notificationsResponse.getStatusCode())
                .as("Notifications response status")
                .isEqualTo(expectedStatus);
    }

    @And("the response contains the received notification for the payment")
    public void responseContainsReceivedNotification() {
        assertThat(notificationsResponse.getResults()).as("Notifications").isNotNull().hasSize(1);
        var notification = notificationsResponse.getResults().get(0);
        assertThat(notification.getTransactionId()).as("Transaction ID").isEqualTo(transactionId);
        assertThat(notification.getUserId()).as("Recipient ID")
                .isEqualTo(receiverCreation.getUser().getId());
        assertThat(notification.getStatus()).as("Notification status").isEqualTo("received");
    }

    @When("the payer accepts the payment request")
    public void payerAcceptsPaymentRequest() {
        login(receiverRequest);
        updateStatus = CucumberHooks.api.updateTransactionRequestStatus(transactionId, "accepted");
    }

    @Then("the request acceptance status is {int}")
    public void requestAcceptanceStatusIs(int expectedStatus) {
        assertThat(updateStatus).as("Request acceptance status").isEqualTo(expectedStatus);
    }

    @And("the requester and payer balances are {long} and {long}")
    public void requesterAndPayerBalancesAre(long requesterBalance, long payerBalance) {
        assertThat(login(senderRequest).getUser().getBalance())
                .as("Requester balance")
                .isEqualTo(requesterBalance);
        assertThat(login(receiverRequest).getUser().getBalance())
                .as("Payer balance")
                .isEqualTo(payerBalance);
    }

    @When("the sender creates a transaction with an unsupported type")
    public void senderCreatesUnsupportedTransaction() {
        login(senderRequest);
        description = "Unsupported transaction " + senderRequest.getUsername();
        transactionResponse = CucumberHooks.api.createTransaction(
                "unsupported",
                "1",
                description,
                senderCreation.getUser().getId(),
                receiverCreation.getUser().getId());
    }

    @Then("transaction creation status is {int}")
    public void transactionCreationStatusIs(int expectedStatus) {
        assertThat(transactionResponse.getStatusCode())
                .as("Transaction creation status")
                .isEqualTo(expectedStatus);
    }

    @And("the transaction response contains a transaction type validation error")
    public void transactionResponseContainsTypeValidationError() {
        assertThat(transactionResponse.getTransaction()).as("Invalid transaction").isNull();
        assertThat(transactionResponse.getErrors())
                .as("Transaction validation errors")
                .isNotNull()
                .anySatisfy(error -> {
                    assertThat(error.getParam()).as("Invalid field").isEqualTo("transactionType");
                    assertThat(error.getLocation()).as("Validation error location").isEqualTo("body");
                });
    }

    @When("the payer updates the request status to {string}")
    public void payerUpdatesRequestStatus(String requestStatus) {
        login(receiverRequest);
        updateStatus = CucumberHooks.api.updateTransactionRequestStatus(transactionId, requestStatus);
    }

    @Then("the request update status is {int}")
    public void requestUpdateStatusIs(int expectedStatus) {
        assertThat(updateStatus).as("Request update status").isEqualTo(expectedStatus);
    }

    @And("the requester and payer balances remain {long} and {long}")
    public void requesterAndPayerBalancesRemain(long requesterBalance, long payerBalance) {
        assertThat(login(senderRequest).getUser().getBalance())
                .as("Requester balance after rejected status")
                .isEqualTo(requesterBalance);
        assertThat(login(receiverRequest).getUser().getBalance())
                .as("Payer balance after rejected status")
                .isEqualTo(payerBalance);
    }

    @When("the sender creates {int} payments of {long} cents")
    public void senderCreatesPayments(int count, long amountCents) {
        transactionResponses.clear();
        transactionId = null;
        expectedAmountCents = amountCents;
        description = "API transaction " + senderRequest.getUsername();
        String amount = BigDecimal.valueOf(amountCents, 2).stripTrailingZeros().toPlainString();
        for (int index = 0; index < count; index++) {
            login(senderRequest);
            CreateTransactionResponse response = CucumberHooks.api.createTransaction(
                    "payment",
                    amount,
                    description,
                    senderCreation.getUser().getId(),
                    receiverCreation.getUser().getId());
            transactionResponses.add(response);
            if (response.getTransaction() != null) {
                transactionId = response.getTransaction().getId();
            }
        }
    }

    @And("the sender likes the payments when {string}")
    public void senderLikesPaymentsWhen(String shouldLike) {
        likeStatuses.clear();
        expectLikes = Boolean.parseBoolean(shouldLike);
        if (expectLikes) {
            login(senderRequest);
            for (CreateTransactionResponse response : transactionResponses) {
                likeStatuses.add(CucumberHooks.api.likeTransaction(
                        LikeRequest.builder()
                                .transactionId(response.getTransaction().getId())
                                .build())
                        .getStatusCode());
            }
        }
    }

    @Then("each payment response and like response is successful")
    public void eachPaymentAndLikeResponseIsSuccessful() {
        assertThat(transactionResponses).as("Payment responses").isNotEmpty()
                .allSatisfy(response -> {
                    assertThat(response.getStatusCode()).isEqualTo(200);
                    assertThat(response.getTransaction()).isNotNull();
                    assertThat(response.getTransaction().getAmount())
                            .isEqualTo(expectedAmountCents);
                    assertThat(response.getTransaction().getDescription()).isEqualTo(description);
                    assertThat(response.getTransaction().getSenderId())
                            .isEqualTo(senderCreation.getUser().getId());
                    assertThat(response.getTransaction().getReceiverId())
                            .isEqualTo(receiverCreation.getUser().getId());
                });
        assertThat(likeStatuses).hasSize(expectLikes ? transactionResponses.size() : 0);
        assertThat(likeStatuses).as("Like response statuses")
                .allSatisfy(status -> assertThat(status).isEqualTo(200));
    }

    private void createAccounts(long senderBalance, long receiverBalance) {
        senderRequest = new CreateUserRequest(senderBalance);
        senderCreation = CucumberHooks.api.createUser(senderRequest);
        assertThat(senderCreation.getStatusCode()).as("sender creation status").isEqualTo(201);
        assertThat(senderCreation.getUser()).as("created sender").isNotNull();

        receiverRequest = new CreateUserRequest(receiverBalance);
        receiverCreation = CucumberHooks.api.createUser(receiverRequest);
        assertThat(receiverCreation.getStatusCode()).as("receiver creation status").isEqualTo(201);
        assertThat(receiverCreation.getUser()).as("created receiver").isNotNull();
    }

    private void createPayment(String amountInDollars) {
        login(senderRequest);
        description = "API transaction " + senderRequest.getUsername();
        transactionResponse = CucumberHooks.api.createTransaction(
                "payment",
                amountInDollars,
                description,
                senderCreation.getUser().getId(),
                receiverCreation.getUser().getId());
        assertThat(transactionResponse.getStatusCode()).as("payment creation status").isEqualTo(200);
        assertThat(transactionResponse.getTransaction()).as("created payment").isNotNull();
        assertThat(transactionResponse.getTransaction().getAmount())
                .as("Payment amount in cents")
                .isEqualTo(Long.parseLong(amountInDollars) * 100L);
        assertThat(transactionResponse.getTransaction().getDescription())
                .as("Payment description")
                .isEqualTo(description);
        assertThat(transactionResponse.getTransaction().getSenderId())
                .as("Payment sender ID")
                .isEqualTo(senderCreation.getUser().getId());
        assertThat(transactionResponse.getTransaction().getReceiverId())
                .as("Payment receiver ID")
                .isEqualTo(receiverCreation.getUser().getId());
        transactionId = transactionResponse.getTransaction().getId();
    }

    private void commentAs(CreateUserRequest account) {
        login(account);
        String content = "API E2E comment " + account.getUsername();
        commentResponse = CucumberHooks.api.addComment(new CommentRequest(transactionId, content));
    }

    private LoginResponse login(CreateUserRequest account) {
        LoginResponse response = CucumberHooks.api.login(account.getUsername(), account.getPassword());
        assertThat(response.getStatusCode()).as("login status").isEqualTo(200);
        assertThat(response.getUser()).as("logged-in user").isNotNull();
        return response;
    }
}
