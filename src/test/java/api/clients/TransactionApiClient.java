package api.clients;

import api.model.response.PublicTransaction;
import api.model.request.CreateTransactionRequest;
import api.model.response.CreateTransactionResponse;
import api.model.response.GetTransactionResponse;
import com.google.gson.Gson;

import com.microsoft.playwright.APIResponse;
import framework.apiConfigs.RestClient;
import com.google.gson.JsonObject;

public class TransactionApiClient {
    private static final String TRANSACTIONS_PATH = "/transactions";

    private final RestClient restClient;
    private final Gson gson;

    public TransactionApiClient(RestClient restClient) {
        this.restClient = restClient;
        this.gson = new Gson();
    }


    public PublicTransaction getTransactions() {
        APIResponse response = restClient.get(TRANSACTIONS_PATH);
        try {
            return gson.fromJson(response.text(), PublicTransaction.class);
        } finally {
            response.dispose();
        }
    }

    public CreateTransactionResponse createTransaction(CreateTransactionRequest request) {
        APIResponse response = restClient.post(TRANSACTIONS_PATH, gson.toJson(request));
        try {
            CreateTransactionResponse transactionResponse =
                    gson.fromJson(response.text(), CreateTransactionResponse.class);
            transactionResponse.setStatusCode(response.status());
            return transactionResponse;
        } finally {
            response.dispose();
        }
    }

    public GetTransactionResponse getTransaction(String transactionId) {
        APIResponse response = restClient.get(TRANSACTIONS_PATH + "/" + transactionId);
        try {
            GetTransactionResponse transactionResponse =
                    gson.fromJson(response.text(), GetTransactionResponse.class);
            transactionResponse.setStatusCode(response.status());
            return transactionResponse;
        } finally {
            response.dispose();
        }
    }

    public int updateTransactionRequestStatus(String transactionId, String requestStatus) {
        JsonObject requestBody = new JsonObject();
        requestBody.addProperty("requestStatus", requestStatus);
        APIResponse response = restClient.patch(
                TRANSACTIONS_PATH + "/" + transactionId,
                gson.toJson(requestBody)
        );
        try {
            return response.status();
        } finally {
            response.dispose();
        }
    }
}
