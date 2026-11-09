package framework.databaseUtils.model.database;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Database {
    private List<DatabaseUser> users;
    private List<DatabaseContact> contacts;
    private List<DatabaseBankAccount> bankaccounts;
    private List<DatabaseTransaction> transactions;
    private List<DatabaseLike> likes;
    private List<DatabaseComment> comments;
    private List<DatabaseNotification> notifications;
    private List<DatabaseBankTransfer> banktransfers;
}
