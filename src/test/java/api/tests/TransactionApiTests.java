package api.tests;

import api.base.BaseApiTest;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
