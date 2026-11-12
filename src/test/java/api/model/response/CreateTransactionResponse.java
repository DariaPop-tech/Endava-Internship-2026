package api.model.response;

import lombok.Data;

@Data
public class CreateTransactionResponse {
    private transient int statusCode;
    private Transaction transaction;

}
