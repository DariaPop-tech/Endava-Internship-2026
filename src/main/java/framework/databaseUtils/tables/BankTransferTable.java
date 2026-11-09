package framework.databaseUtils.tables;

import framework.databaseUtils.AbstractTable;
import framework.databaseUtils.DatabaseConnectionUtils;
import framework.databaseUtils.connections.IDbConnection;
import framework.databaseUtils.model.database.DatabaseBankTransfer;

import java.util.List;

public class BankTransferTable extends AbstractTable<DatabaseBankTransfer> {
    public BankTransferTable() {
        this(DatabaseConnectionUtils.createConnection());
    }


    public BankTransferTable(IDbConnection connection) {
        super(connection);
    }

    @Override
    public boolean isRowPresent(String id) {
        return !getRowsForId("id", id).isEmpty();
    }

    @Override
    public List<DatabaseBankTransfer> getRowsForId(String column, String id) {
        return getConnection().getRowsForId("banktransfers", column, id, DatabaseBankTransfer.class);
    }
}
