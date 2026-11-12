package api.clients;

import api.model.request.ListBankAccountRequest;
import api.model.request.CreateBankAccountRequest;
import api.model.request.DeleteBankAccountRequest;
import api.model.response.ListBankAccountResponse;
import api.model.response.CreateBankAccountResponse;
import api.model.response.DeleteBankAccountResponse;
import com.google.gson.Gson;
import com.microsoft.playwright.APIResponse;
import framework.apiConfigs.GraphQlClient;

public class BankAccountApiClient {
    private final GraphQlClient graphQlClient;
    private final Gson gson;

    public BankAccountApiClient(GraphQlClient graphQlClient) {
        this.graphQlClient = graphQlClient;
        this.gson = new Gson();
    }

    public ListBankAccountResponse listBankAccounts() {
        return listBankAccounts(new ListBankAccountRequest());
    }

    public ListBankAccountResponse listBankAccounts(ListBankAccountRequest request) {
        APIResponse response = graphQlClient.executeJson(gson.toJson(request));
        try {
            return gson.fromJson(response.text(), ListBankAccountResponse.class);
        } finally {
            response.dispose();
        }
    }

    public CreateBankAccountResponse createBankAccount(CreateBankAccountRequest request) {
        APIResponse response = graphQlClient.executeJson(gson.toJson(request));
        try {
            return gson.fromJson(response.text(), CreateBankAccountResponse.class);
        } finally {
            response.dispose();
        }
    }

    public DeleteBankAccountResponse deleteBankAccount(String id) {
        return deleteBankAccount(new DeleteBankAccountRequest(id));
    }

    public DeleteBankAccountResponse deleteBankAccount(DeleteBankAccountRequest request) {
        APIResponse response = graphQlClient.executeJson(gson.toJson(request));
        try {
            return gson.fromJson(response.text(), DeleteBankAccountResponse.class);
        } finally {
            response.dispose();
        }
    }
}
