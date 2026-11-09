package api.tests;

import api.base.BaseApiTest;
import api.model.request.CreateTransactionRequest;
import api.model.request.CreateUserRequest;
import api.model.response.CreateTransactionResponse;
import api.model.response.CreateUserResponse;
import api.model.response.LoginResponse;
import api.model.response.User;
import api.utils.ConversionUtils;
import framework.apiConfigs.HttpStatus;
import framework.databaseUtils.model.database.DatabaseBankTransfer;
import framework.databaseUtils.model.database.DatabaseNotification;
import framework.databaseUtils.model.database.DatabaseTransaction;
import framework.databaseUtils.tables.BankTransferTable;
import framework.databaseUtils.tables.NotificationTable;
import framework.databaseUtils.tables.TransactionTable;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Tag("e2e")
public class TransactionApiTests extends BaseApiTest {

    @Test
    void createTransactionAsLoggedInUser() {

        //Create Sender account
        CreateUserRequest senderRequest = new CreateUserRequest(1000L);
        CreateUserResponse senderCreation = userApi.createUser(senderRequest);
        assertEquals(HttpStatus.CREATED.getCode(), senderCreation.getStatusCode(),
                "Incorrect sender account creation status code");
        assertNotNull(senderCreation.getUser(), "Created sender account was not returned");

        //Create Receiver account
        CreateUserRequest receiverRequest = new CreateUserRequest();
        CreateUserResponse receiverCreation = userApi.createUser(receiverRequest);
        assertEquals(HttpStatus.CREATED.getCode(), receiverCreation.getStatusCode(),
                "Incorrect receiver account creation status code");
        assertNotNull(receiverCreation.getUser(), "Created receiver account was not returned");

        //Login with sender account
        LoginResponse loginResponse = loginApi.login(senderRequest.getUsername(), senderRequest.getPassword());
        assertEquals(HttpStatus.OK.getCode(), loginResponse.getStatusCode(),
                "Incorrect login status code");
        assertNotNull(loginResponse.getUser(), "Login response did not contain a user");

        User sender = senderCreation.getUser();
        User receiver = receiverCreation.getUser();
        String description = "API transaction " + senderRequest.getUsername();

        //Create transaction from sender -> receiver
        CreateTransactionRequest transactionRequest = new CreateTransactionRequest(
                "payment", "59", description, sender.getId(), receiver.getId());

        CreateTransactionResponse transactionResponse = transactionApi.createTransaction(transactionRequest);
        assertEquals(HttpStatus.OK.getCode(), transactionResponse.getStatusCode(),
                "Incorrect transaction creation status code");
        assertNotNull(transactionResponse.getTransaction(), "Created transaction was not returned");

        CreateTransactionResponse.Transaction transaction = transactionResponse.getTransaction();
        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(transaction.getId()).as("Created transaction ID").isNotBlank();
        softly.assertThat(transaction.getAmount()).as("Transaction amount in cents").isEqualTo(5900);
        softly.assertThat(transaction.getDescription()).as("Transaction description").isEqualTo(description);
        softly.assertThat(transaction.getSenderId()).as("Transaction sender ID").isEqualTo(sender.getId());
        softly.assertThat(transaction.getReceiverId()).as("Transaction receiver ID").isEqualTo(receiver.getId());
        softly.assertThat(transaction.getStatus()).as("Transaction status").isEqualTo("complete");
        softly.assertAll();

        BankTransferTable bankTransferTable = new BankTransferTable();
        List<DatabaseBankTransfer> databaseBankTransfersList = bankTransferTable.getRowsForId(sender.getId());
        databaseBankTransfersList.forEach(databaseBankTransfer -> {
            System.out.println(databaseBankTransfer.toString());
        });

        TransactionTable transactionTable = new TransactionTable();
        List<DatabaseTransaction> databaseTransactionList = transactionTable.getRowsForId(sender.getId());
        databaseTransactionList.forEach(databaseTransaction -> {
            System.out.println(databaseTransaction.toString());
        });

        NotificationTable notificationTable = new NotificationTable();
        List<DatabaseNotification> databaseNotificationList = notificationTable.getRowsForId(receiver.getId());
        databaseNotificationList.forEach(databaseNotification -> {
            System.out.println(databaseNotification.toString());
        });

    }

    static Stream<Arguments> userData() {
        return Stream.of(
                Arguments.of(10000L, 2300L, 1),
                Arguments.of(10000L, 2300L, 2)
        );
    }

    @ParameterizedTest(name = "Create e2e transaction data for {0} {1} {2}")
    @MethodSource("userData")
    void createTransactions(Long initialBalanceInCents, Long transactionAmountInCents, int numberOfTransactions) {

        //Create Sender account
        CreateUserRequest senderRequest = new CreateUserRequest(initialBalanceInCents);
        CreateUserResponse senderCreation = userApi.createUser(senderRequest);
        assertEquals(HttpStatus.CREATED.getCode(), senderCreation.getStatusCode(),
                "Incorrect sender account creation status code");
        assertNotNull(senderCreation.getUser(), "Created sender account was not returned");

        //Create Receiver account
        CreateUserRequest receiverRequest = new CreateUserRequest();
        CreateUserResponse receiverCreation = userApi.createUser(receiverRequest);
        assertEquals(HttpStatus.CREATED.getCode(), receiverCreation.getStatusCode(),
                "Incorrect receiver account creation status code");
        assertNotNull(receiverCreation.getUser(), "Created receiver account was not returned");

        //Login with sender account
        LoginResponse loginResponse = loginApi.login(senderRequest.getUsername(), senderRequest.getPassword());
        assertEquals(HttpStatus.OK.getCode(), loginResponse.getStatusCode(),
                "Incorrect login status code");
        assertNotNull(loginResponse.getUser(), "Login response did not contain a user");

        User sender = senderCreation.getUser();
        User receiver = receiverCreation.getUser();
        String description = "API transaction " + senderRequest.getUsername();

        //Create transaction from sender -> receiver
        for (int i = 0; i < numberOfTransactions; i++) {

            CreateTransactionRequest transactionRequest = new CreateTransactionRequest(
                    "payment", ConversionUtils.obtainUnitsAmountAsString(transactionAmountInCents), description, sender.getId(), receiver.getId());

            CreateTransactionResponse transactionResponse = transactionApi.createTransaction(transactionRequest);
            assertEquals(HttpStatus.OK.getCode(), transactionResponse.getStatusCode(),
                    "Incorrect transaction creation status code");
            assertNotNull(transactionResponse.getTransaction(), "Created transaction was not returned");

            CreateTransactionResponse.Transaction transaction = transactionResponse.getTransaction();
            SoftAssertions softly = new SoftAssertions();
            softly.assertThat(transaction.getId()).as("Created transaction ID").isNotBlank();
            softly.assertThat(transaction.getAmount()).as("Transaction amount in cents").isEqualTo(transactionAmountInCents);
            softly.assertThat(transaction.getDescription()).as("Transaction description").isEqualTo(description);
            softly.assertThat(transaction.getSenderId()).as("Transaction sender ID").isEqualTo(sender.getId());
            softly.assertThat(transaction.getReceiverId()).as("Transaction receiver ID").isEqualTo(receiver.getId());
            softly.assertThat(transaction.getStatus()).as("Transaction status").isEqualTo("complete");
            softly.assertAll();
        }

        //Database Validations
        BankTransferTable bankTransferTable = new BankTransferTable();
        List<DatabaseBankTransfer> databaseBankTransfersList = bankTransferTable.getRowsForId(sender.getId());
        databaseBankTransfersList.forEach(databaseBankTransfer -> {
            System.out.println(databaseBankTransfer.toString());
        });

        TransactionTable transactionTable = new TransactionTable();
        List<DatabaseTransaction> databaseTransactionList = transactionTable.getRowsForId(sender.getId());
        databaseTransactionList.forEach(databaseTransaction -> {
            System.out.println(databaseTransaction.toString());
        });

        NotificationTable notificationTable = new NotificationTable();
        List<DatabaseNotification> databaseNotificationList = notificationTable.getRowsForId(receiver.getId());
        databaseNotificationList.forEach(databaseNotification -> {
            System.out.println(databaseNotification.toString());
        });

    }
}
