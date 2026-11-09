package framework.databaseUtils.tables;

import framework.databaseUtils.AbstractTable;
import framework.databaseUtils.DatabaseConnectionUtils;
import framework.databaseUtils.connections.IDbConnection;
import framework.databaseUtils.model.database.DatabaseTransaction;

import java.util.List;

public class TransactionTable extends AbstractTable<DatabaseTransaction> {
    public TransactionTable() {
        this(DatabaseConnectionUtils.createConnection());
    }

    @Override
    protected String getMainColumnName() {
        return "senderId";
    }

    public TransactionTable(IDbConnection connection) {
        super(connection);
    }

    @Override
    public boolean isRowPresent(String id) {
        return !getRowsForId("id", id).isEmpty();
    }

    @Override
    public List<DatabaseTransaction> getRowsForId(String column, String id) {
        return getConnection().getRowsForId("transactions", column, id, DatabaseTransaction.class);
    }

}
