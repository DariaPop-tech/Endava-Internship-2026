package framework.databaseUtils.model.database;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DatabaseBankTransfer {
    private String id;
    private String uuid;
    private String userId;
    private String source;
    private Long amount;
    private String type;
    private String transactionId;
    private String createdAt;
    private String modifiedAt;
}
