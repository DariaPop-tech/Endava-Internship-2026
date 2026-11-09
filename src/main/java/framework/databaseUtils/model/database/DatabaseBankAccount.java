package framework.databaseUtils.model.database;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DatabaseBankAccount {
    private String id;
    private String uuid;
    private String userId;
    private String bankName;
    private String accountNumber;
    private String routingNumber;
    private Boolean isDeleted;
    private String createdAt;
    private String modifiedAt;
}
