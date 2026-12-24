package api.model.response;

import lombok.Data;

@Data
public class GetTransactionResponse {
    private transient int statusCode;
    private Transaction transaction;
}
