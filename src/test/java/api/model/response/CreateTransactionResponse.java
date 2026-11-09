package api.model.response;

import lombok.Data;

@Data
public class CreateTransactionResponse {
    private transient int statusCode;
    private Transaction transaction;

    @Data
    public static class Transaction {
        private String id;
        private String uuid;
        private long amount;
        private String description;
        private String receiverId;
        private String senderId;
        private String status;
        private String createdAt;
        private String modifiedAt;
    }
}
