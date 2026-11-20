package api.tests;

import api.base.BaseApiTest;
import api.model.request.CommentRequest;
import api.model.request.CreateTransactionRequest;
import api.model.request.CreateUserRequest;
import api.model.request.LikeRequest;
import api.model.response.*;
import api.utils.ConversionUtils;
import api.validations.apiResponse.CreateTransactionResponseValidation;
import api.validations.apiResponse.CreateUserResponseValidation;
import api.validations.apiResponse.LikeResponseValidation;
import api.validations.apiResponse.LoginResponseValidation;
import api.validations.database.NotificationTableVerifications;
import api.validations.database.TransactionTableValidations;
import framework.databaseUtils.model.BankTransferRow;
import framework.databaseUtils.model.LikeRow;
import framework.databaseUtils.model.NotificationRow;
import framework.databaseUtils.model.TransactionRow;
import framework.databaseUtils.tables.BankTransferTable;
import framework.databaseUtils.tables.LikeTable;
import framework.databaseUtils.tables.NotificationTable;
import framework.databaseUtils.tables.TransactionTable;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.assertj.core.api.SoftAssertions;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Tag("e2e")
public class TransactionApiTests extends BaseApiTest {

    @Tag("API-Tests")
    @Test
    void createTransactionAsLoggedInUser() {

        //Create Sender account
        CreateUserRequest senderRequest = new CreateUserRequest(1000L);
        CreateUserResponse senderCreation = userApi.createUser(senderRequest);
        api.validations.apiResponse.CreateUserResponseValidation.validateResponse(senderCreation);

        //Create Receiver account
        CreateUserRequest receiverRequest = new CreateUserRequest();
        CreateUserResponse receiverCreation = userApi.createUser(receiverRequest);
        CreateUserResponseValidation.validateResponse(receiverCreation);

        //Login with sender account
        LoginResponse loginResponse = loginApi.login(senderRequest.getUsername(), senderRequest.getPassword());
        LoginResponseValidation.validateResponse(loginResponse);

        User sender = senderCreation.getUser();
        User receiver = receiverCreation.getUser();
        String description = "API transaction " + senderRequest.getUsername();

        //Create transaction from sender -> receiver
        CreateTransactionRequest transactionRequest = new CreateTransactionRequest(
                "payment", "59", description, sender.getId(), receiver.getId());

        CreateTransactionResponse transactionResponse = transactionApi.createTransaction(transactionRequest);
        CreateTransactionResponseValidation.validateResponse(transactionResponse, 5900L, description,
                sender.getId(), receiver.getId());

        BankTransferTable bankTransferTable = new BankTransferTable();
        List<BankTransferRow> bankTransfersListRow = bankTransferTable.getRowsForId(sender.getId());
        assertEquals(1, bankTransfersListRow.size(), "Incorrect bank transfer list size for sender");
        assertEquals(0, bankTransferTable.getRowsForId(receiver.getId()).size(),
                "Incorrect bank transfer list size for receiver");

        TransactionTable transactionTable = new TransactionTable();
        List<TransactionRow> transactionRowList = transactionTable.getRowsForId(sender.getId());
        TransactionTableValidations.validateTableRows(transactionRowList, 1, 5900L, description,
                sender.getId(), receiver.getId());

        NotificationTable notificationTable = new NotificationTable();
        List<NotificationRow> notificationRowList = notificationTable.getRowsForId(receiver.getId());
        NotificationTableVerifications.validateTableRows(notificationRowList, receiver.getId(),
                Set.of(transactionResponse.getTransaction().getId()), Set.of());

    }

    @Tag("API-Tests")
    @Test
    void receiverCanCommentOnCreatedTransaction() {
        CreateUserRequest senderRequest = new CreateUserRequest(10000L);
        CreateUserResponse senderCreation = userApi.createUser(senderRequest);
        CreateUserResponseValidation.validateResponse(senderCreation);

        CreateUserRequest receiverRequest = new CreateUserRequest();
        CreateUserResponse receiverCreation = userApi.createUser(receiverRequest);
        CreateUserResponseValidation.validateResponse(receiverCreation);

        LoginResponse senderLogin = loginApi.login(
                senderRequest.getUsername(), senderRequest.getPassword());
        LoginResponseValidation.validateResponse(senderLogin);

        User sender = senderCreation.getUser();
        User receiver = receiverCreation.getUser();
        String description = "API E2E transaction " + senderRequest.getUsername();
        CreateTransactionRequest transactionRequest = new CreateTransactionRequest(
                "payment", "1", description, sender.getId(), receiver.getId());

        CreateTransactionResponse transactionResponse =
                transactionApi.createTransaction(transactionRequest);
        CreateTransactionResponseValidation.validateResponse(
                transactionResponse, 100L, description, sender.getId(), receiver.getId());

        LoginResponse receiverLogin = loginApi.login(
                receiverRequest.getUsername(), receiverRequest.getPassword());
        LoginResponseValidation.validateResponse(receiverLogin);

        String commentContent = "API E2E comment " + senderRequest.getUsername();
        CommentResponse commentResponse = commentApi.addComment(new CommentRequest(
                transactionResponse.getTransaction().getId(), commentContent));

        assertEquals(200, commentResponse.getStatusCode(),
                "Incorrect transaction comment status code");
        assertThat(commentResponse.getMessage())
                .as("Comment response body")
                .isNotBlank();
    }

    @Tag("API-Tests")
    @Test
    void receiverCanLikeReceivedTransaction() {
        CreateUserRequest senderRequest = new CreateUserRequest(10000L);
        CreateUserResponse senderCreation = userApi.createUser(senderRequest);
        CreateUserResponseValidation.validateResponse(senderCreation);

        CreateUserRequest receiverRequest = new CreateUserRequest();
        CreateUserResponse receiverCreation = userApi.createUser(receiverRequest);
        CreateUserResponseValidation.validateResponse(receiverCreation);

        LoginResponse senderLogin = loginApi.login(
                senderRequest.getUsername(), senderRequest.getPassword());
        LoginResponseValidation.validateResponse(senderLogin);

        User sender = senderCreation.getUser();
        User receiver = receiverCreation.getUser();
        String description = "API E2E transaction " + senderRequest.getUsername();
        CreateTransactionRequest transactionRequest = new CreateTransactionRequest(
                "payment", "1", description, sender.getId(), receiver.getId());

        CreateTransactionResponse transactionResponse =
                transactionApi.createTransaction(transactionRequest);
        CreateTransactionResponseValidation.validateResponse(
                transactionResponse, 100L, description, sender.getId(), receiver.getId());

        LoginResponse receiverLogin = loginApi.login(
                receiverRequest.getUsername(), receiverRequest.getPassword());
        LoginResponseValidation.validateResponse(receiverLogin);

        LikeResponse likeResponse = likeApi.likeTransaction(
                LikeRequest.builder()
                        .transactionId(transactionResponse.getTransaction().getId())
                        .build());
        LikeResponseValidation.validateResponse(likeResponse);
    }

    @Tag("API-Tests")
    @Test
    void receiverCanRetrieveNotificationForReceivedTransaction() {
        CreateUserRequest senderRequest = new CreateUserRequest(10000L);
        CreateUserResponse senderCreation = userApi.createUser(senderRequest);
        CreateUserResponseValidation.validateResponse(senderCreation);

        CreateUserRequest receiverRequest = new CreateUserRequest();
        CreateUserResponse receiverCreation = userApi.createUser(receiverRequest);
        CreateUserResponseValidation.validateResponse(receiverCreation);

        LoginResponse senderLogin = loginApi.login(
                senderRequest.getUsername(), senderRequest.getPassword());
        LoginResponseValidation.validateResponse(senderLogin);

        User sender = senderCreation.getUser();
        User receiver = receiverCreation.getUser();
        String description = "API E2E transaction " + senderRequest.getUsername();
        CreateTransactionRequest transactionRequest = new CreateTransactionRequest(
                "payment", "1", description, sender.getId(), receiver.getId());

        CreateTransactionResponse transactionResponse =
                transactionApi.createTransaction(transactionRequest);
        CreateTransactionResponseValidation.validateResponse(
                transactionResponse, 100L, description, sender.getId(), receiver.getId());

        LoginResponse receiverLogin = loginApi.login(
                receiverRequest.getUsername(), receiverRequest.getPassword());
        LoginResponseValidation.validateResponse(receiverLogin);

        NotificationsResponse notificationsResponse = notificationApi.getNotifications();
        assertEquals(200, notificationsResponse.getStatusCode(),
                "Incorrect notifications status code");
        assertThat(notificationsResponse.getResults())
                .as("Notifications returned for the newly created receiver")
                .isNotNull()
                .hasSize(1);

        Notification notification = notificationsResponse.getResults().get(0);
        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(notification.getTransactionId())
                .as("Notification transaction ID")
                .isEqualTo(transactionResponse.getTransaction().getId());
        softly.assertThat(notification.getUserId())
                .as("Notification recipient ID")
                .isEqualTo(receiver.getId());
        softly.assertThat(notification.getStatus())
                .as("Notification status")
                .isEqualTo("received");
        softly.assertAll();
    }

    static Stream<Arguments> transactionCommenterRoles() {
        return Stream.of(
                Arguments.of(true),
                Arguments.of(false)
        );
    }

    @Tag("API-Tests")
    @ParameterizedTest(name = "comment can be added by sender={0}")
    @MethodSource("transactionCommenterRoles")
    void senderOrReceiverCanCommentOnTransaction(boolean commentAsSender) {
        CreateUserRequest senderRequest = new CreateUserRequest(10000L);
        CreateUserResponse senderCreation = userApi.createUser(senderRequest);
        CreateUserResponseValidation.validateResponse(senderCreation);

        CreateUserRequest receiverRequest = new CreateUserRequest();
        CreateUserResponse receiverCreation = userApi.createUser(receiverRequest);
        CreateUserResponseValidation.validateResponse(receiverCreation);

        LoginResponse senderLogin = loginApi.login(
                senderRequest.getUsername(), senderRequest.getPassword());
        LoginResponseValidation.validateResponse(senderLogin);

        User sender = senderCreation.getUser();
        User receiver = receiverCreation.getUser();
        String description = "API E2E transaction " + senderRequest.getUsername();
        CreateTransactionRequest transactionRequest = new CreateTransactionRequest(
                "payment", "1", description, sender.getId(), receiver.getId());

        CreateTransactionResponse transactionResponse =
                transactionApi.createTransaction(transactionRequest);
        CreateTransactionResponseValidation.validateResponse(
                transactionResponse, 100L, description, sender.getId(), receiver.getId());

        CreateUserRequest commenterRequest = commentAsSender ? senderRequest : receiverRequest;
        LoginResponse commenterLogin = loginApi.login(
                commenterRequest.getUsername(), commenterRequest.getPassword());
        LoginResponseValidation.validateResponse(commenterLogin);

        String commentContent = "API E2E comment " + commenterRequest.getUsername();
        CommentResponse commentResponse = commentApi.addComment(new CommentRequest(
                transactionResponse.getTransaction().getId(), commentContent));

        assertEquals(200, commentResponse.getStatusCode(),
                "Incorrect transaction comment status code for sender=" + commentAsSender);
        assertThat(commentResponse.getMessage())
                .as("Comment response body for sender=%s", commentAsSender)
                .isNotBlank();
    }

    @Tag("API-Tests")
    @Test
    void receiverCanAcceptPaymentRequest() {
        CreateUserRequest requesterRequest = new CreateUserRequest();
        CreateUserResponse requesterCreation = userApi.createUser(requesterRequest);
        CreateUserResponseValidation.validateResponse(requesterCreation);

        CreateUserRequest payerRequest = new CreateUserRequest(1000L);
        CreateUserResponse payerCreation = userApi.createUser(payerRequest);
        CreateUserResponseValidation.validateResponse(payerCreation);

        LoginResponse requesterLogin = loginApi.login(
                requesterRequest.getUsername(), requesterRequest.getPassword());
        LoginResponseValidation.validateResponse(requesterLogin);

        User requester = requesterCreation.getUser();
        User payer = payerCreation.getUser();
        String description = "API E2E request " + requesterRequest.getUsername();
        CreateTransactionRequest transactionRequest = new CreateTransactionRequest(
                "request", "1", description, requester.getId(), payer.getId());

        CreateTransactionResponse transactionResponse =
                transactionApi.createTransaction(transactionRequest);
        assertEquals(200, transactionResponse.getStatusCode(),
                "Incorrect payment request creation status code");
        assertNotNull(transactionResponse.getTransaction(),
                "Created payment request was not returned");

        Transaction pendingRequest = transactionResponse.getTransaction();
        SoftAssertions pendingAssertions = new SoftAssertions();
        pendingAssertions.assertThat(pendingRequest.getId())
                .as("Created payment request ID")
                .isNotBlank();
        pendingAssertions.assertThat(pendingRequest.getAmount())
                .as("Requested amount in cents")
                .isEqualTo(100L);
        pendingAssertions.assertThat(pendingRequest.getSenderId())
                .as("Requester ID")
                .isEqualTo(requester.getId());
        pendingAssertions.assertThat(pendingRequest.getReceiverId())
                .as("Payer ID")
                .isEqualTo(payer.getId());
        pendingAssertions.assertThat(pendingRequest.getStatus())
                .as("Initial transaction status")
                .isEqualTo("pending");
        pendingAssertions.assertThat(pendingRequest.getRequestStatus())
                .as("Initial request status")
                .isEqualTo("pending");
        pendingAssertions.assertAll();

        LoginResponse payerLogin = loginApi.login(
                payerRequest.getUsername(), payerRequest.getPassword());
        LoginResponseValidation.validateResponse(payerLogin);

        int acceptStatus = transactionApi.updateTransactionRequestStatus(
                pendingRequest.getId(), "accepted");
        assertEquals(204, acceptStatus, "Incorrect payment request acceptance status code");

        LoginResponse updatedRequesterLogin = loginApi.login(
                requesterRequest.getUsername(), requesterRequest.getPassword());
        LoginResponseValidation.validateResponse(updatedRequesterLogin);
        LoginResponse updatedPayerLogin = loginApi.login(
                payerRequest.getUsername(), payerRequest.getPassword());
        LoginResponseValidation.validateResponse(updatedPayerLogin);

        SoftAssertions balanceAssertions = new SoftAssertions();
        balanceAssertions.assertThat(updatedRequesterLogin.getUser().getBalance())
                .as("Requester balance after acceptance")
                .isEqualTo(100L);
        balanceAssertions.assertThat(updatedPayerLogin.getUser().getBalance())
                .as("Payer balance after acceptance")
                .isEqualTo(900L);
        balanceAssertions.assertAll();
    }

    @Tag("API-Tests")
    @Test
    void rejectsTransactionWithUnsupportedType() {
        CreateUserRequest senderRequest = new CreateUserRequest(10000L);
        CreateUserResponse senderCreation = userApi.createUser(senderRequest);
        CreateUserResponseValidation.validateResponse(senderCreation);

        CreateUserRequest receiverRequest = new CreateUserRequest();
        CreateUserResponse receiverCreation = userApi.createUser(receiverRequest);
        CreateUserResponseValidation.validateResponse(receiverCreation);

        LoginResponse loginResponse = loginApi.login(
                senderRequest.getUsername(), senderRequest.getPassword());
        LoginResponseValidation.validateResponse(loginResponse);

        CreateTransactionRequest transactionRequest = new CreateTransactionRequest(
                "unsupported",
                "1",
                "Invalid transaction type " + senderRequest.getUsername(),
                senderCreation.getUser().getId(),
                receiverCreation.getUser().getId());

        CreateTransactionResponse transactionResponse =
                transactionApi.createTransaction(transactionRequest);

        assertEquals(422, transactionResponse.getStatusCode(),
                "Expected validation failure for an unsupported transaction type");
        assertThat(transactionResponse.getTransaction())
                .as("Transaction response for an invalid request")
                .isNull();
        assertThat(transactionResponse.getErrors())
                .as("Transaction validation errors")
                .isNotNull()
                .anySatisfy(error -> {
                    assertThat(error.getParam())
                            .as("Invalid request field")
                            .isEqualTo("transactionType");
                    assertThat(error.getLocation())
                            .as("Validation error location")
                            .isEqualTo("body");
                });
    }

    static Stream<Arguments> invalidRequestStatuses() {
        return Stream.of(
                Arguments.of("completed"),
                Arguments.of("cancelled")
        );
    }

    @Tag("API-Tests")
    @ParameterizedTest(name = "rejects request status {0}")
    @MethodSource("invalidRequestStatuses")
    void rejectsPaymentRequestUpdateWithInvalidStatus(String invalidRequestStatus) {
        CreateUserRequest requesterRequest = new CreateUserRequest();
        CreateUserResponse requesterCreation = userApi.createUser(requesterRequest);
        CreateUserResponseValidation.validateResponse(requesterCreation);

        CreateUserRequest payerRequest = new CreateUserRequest(1000L);
        CreateUserResponse payerCreation = userApi.createUser(payerRequest);
        CreateUserResponseValidation.validateResponse(payerCreation);

        LoginResponse requesterLogin = loginApi.login(
                requesterRequest.getUsername(), requesterRequest.getPassword());
        LoginResponseValidation.validateResponse(requesterLogin);

        User requester = requesterCreation.getUser();
        User payer = payerCreation.getUser();
        String description = "API invalid request status " + requesterRequest.getUsername();
        CreateTransactionRequest transactionRequest = new CreateTransactionRequest(
                "request", "1", description, requester.getId(), payer.getId());

        CreateTransactionResponse transactionResponse =
                transactionApi.createTransaction(transactionRequest);
        assertEquals(200, transactionResponse.getStatusCode(),
                "Incorrect payment request creation status code");
        assertNotNull(transactionResponse.getTransaction(),
                "Created payment request was not returned");
        assertEquals("pending", transactionResponse.getTransaction().getRequestStatus(),
                "New payment request should be pending");

        LoginResponse payerLogin = loginApi.login(
                payerRequest.getUsername(), payerRequest.getPassword());
        LoginResponseValidation.validateResponse(payerLogin);

        int updateStatus = transactionApi.updateTransactionRequestStatus(
                transactionResponse.getTransaction().getId(), invalidRequestStatus);
        assertEquals(422, updateStatus,
                "Expected validation failure for request status " + invalidRequestStatus);

        LoginResponse updatedRequesterLogin = loginApi.login(
                requesterRequest.getUsername(), requesterRequest.getPassword());
        LoginResponseValidation.validateResponse(updatedRequesterLogin);
        LoginResponse updatedPayerLogin = loginApi.login(
                payerRequest.getUsername(), payerRequest.getPassword());
        LoginResponseValidation.validateResponse(updatedPayerLogin);

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(updatedRequesterLogin.getUser().getBalance())
                .as("Requester balance after invalid status %s", invalidRequestStatus)
                .isZero();
        softly.assertThat(updatedPayerLogin.getUser().getBalance())
                .as("Payer balance after invalid status %s", invalidRequestStatus)
                .isEqualTo(1000L);
        softly.assertAll();
    }

    static Stream<Arguments> userData() {
        return Stream.of(
                Arguments.of(10000L, 2300L, 1, false),
                Arguments.of(10000L, 2300L, 2, true)
        );
    }

    @Tag("API-Tests")
    @ParameterizedTest(name = "Create e2e transaction data for {0} {1} {2} {3}")
    @MethodSource("userData")
    void createTransactions(Long initialBalanceInCents, Long transactionAmountInCents, int numberOfTransactions, boolean areTransactionsLiked) {

        //Create Sender account
        CreateUserRequest senderRequest = new CreateUserRequest(initialBalanceInCents);
        CreateUserResponse senderCreation = userApi.createUser(senderRequest);
        CreateUserResponseValidation.validateResponse(senderCreation);

        //Create Receiver account
        CreateUserRequest receiverRequest = new CreateUserRequest();
        CreateUserResponse receiverCreation = userApi.createUser(receiverRequest);
        CreateUserResponseValidation.validateResponse(receiverCreation);

        //Login with sender account
        LoginResponse loginResponse = loginApi.login(senderRequest.getUsername(), senderRequest.getPassword());
        LoginResponseValidation.validateResponse(loginResponse);

        User sender = senderCreation.getUser();
        User receiver = receiverCreation.getUser();
        String description = "API transaction " + senderRequest.getUsername();
        List<String> transactionIds = new ArrayList<>();
        List<String> likedTransactionIds = new ArrayList<>();
        //Create transaction from sender -> receiver
        for (int i = 0; i < numberOfTransactions; i++) {

            CreateTransactionRequest transactionRequest = new CreateTransactionRequest(
                    "payment", ConversionUtils.obtainUnitsAmountAsString(transactionAmountInCents), description, sender.getId(), receiver.getId());

            CreateTransactionResponse transactionResponse = transactionApi.createTransaction(transactionRequest);
            CreateTransactionResponseValidation.validateResponse(transactionResponse, transactionAmountInCents,
                    description, sender.getId(), receiver.getId());

            String transactionId = transactionResponse.getTransaction().getId();
            transactionIds.add(transactionId);
            if (areTransactionsLiked) {
                likedTransactionIds.add(transactionId);
            }
        }

        likedTransactionIds.forEach(id -> {
            LikeResponse likeResponse = likeApi.likeTransaction(LikeRequest.builder().transactionId(id).build());
            LikeResponseValidation.validateResponse(likeResponse);
        });


        //Database Validations
        BankTransferTable bankTransferTable = new BankTransferTable();
        List<BankTransferRow> bankTransfersListRow = bankTransferTable.getRowsForId(sender.getId());
        assertEquals(0, bankTransfersListRow.size(), "Incorrect bank transfer list size for sender");

        List<BankTransferRow> bankTransfersListReceiverRow = bankTransferTable.getRowsForId(receiver.getId());
        assertEquals(0, bankTransfersListReceiverRow.size(), "Incorrect bank transfer list size for receiver");

        TransactionTable transactionTable = new TransactionTable();

        List<TransactionRow> transactionRowList = transactionTable.getRowsForId(sender.getId());
        TransactionTableValidations.validateTableRows(transactionRowList, numberOfTransactions,
                transactionAmountInCents, description, sender.getId(), receiver.getId());

        NotificationTable notificationTable = new NotificationTable();
        List<NotificationRow> notificationRowList = notificationTable.getRowsForId(receiver.getId());

        NotificationTableVerifications.validateTableRows(notificationRowList, receiver.getId(),
                Set.copyOf(transactionIds), Set.copyOf(likedTransactionIds));

        List<LikeRow> likeRows = new LikeTable().getRowsForId(sender.getId());
        assertEquals(likedTransactionIds.size(), likeRows.size(), "Incorrect like row count for sender");
        Set<String> persistedLikedTransactionIds = likeRows.stream()
                .map(LikeRow::getTransactionId)
                .collect(Collectors.toSet());
        assertEquals(Set.copyOf(likedTransactionIds), persistedLikedTransactionIds,
                "Persisted likes did not match the liked transactions");

    }
}
