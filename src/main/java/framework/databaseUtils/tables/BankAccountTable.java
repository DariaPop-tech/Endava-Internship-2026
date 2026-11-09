package framework.databaseUtils.tables;

import framework.databaseUtils.AbstractTable;
import framework.databaseUtils.DatabaseConnectionUtils;
import framework.databaseUtils.connections.IDbConnection;
import framework.databaseUtils.model.database.DatabaseBankAccount;

import java.util.List;

public class BankAccountTable extends AbstractTable<DatabaseBankAccount> {
    public BankAccountTable() {
        this(DatabaseConnectionUtils.createConnection());
    }

    public BankAccountTable(IDbConnection connection) {
        super(connection);
    }

    @Override
    public boolean isRowPresent(String id) {
        return !getRowsForId("id", id).isEmpty();
    }

    @Override
    public List<DatabaseBankAccount> getRowsForId(String column, String id) {
        return getConnection().getRowsForId("bankaccounts", column, id, DatabaseBankAccount.class);
    }
}
