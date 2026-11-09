package framework.databaseUtils.tables;

import framework.databaseUtils.AbstractTable;
import framework.databaseUtils.DatabaseConnectionUtils;
import framework.databaseUtils.connections.IDbConnection;
import framework.databaseUtils.model.database.DatabaseContact;

import java.util.List;

public class ContactsTable extends AbstractTable<DatabaseContact> {
    public ContactsTable() {
        this(DatabaseConnectionUtils.createConnection());
    }


    public ContactsTable(IDbConnection connection) {
        super(connection);
    }

    @Override
    public boolean isRowPresent(String id) {
        return !getRowsForId("id", id).isEmpty();
    }

    @Override
    public List<DatabaseContact> getRowsForId(String column, String id) {
        return getConnection().getRowsForId("contacts", column, id, DatabaseContact.class);
    }
}
