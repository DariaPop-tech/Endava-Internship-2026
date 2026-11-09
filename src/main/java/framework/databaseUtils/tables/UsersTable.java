package framework.databaseUtils.tables;

import framework.databaseUtils.AbstractTable;
import framework.databaseUtils.DatabaseConnectionUtils;
import framework.databaseUtils.connections.IDbConnection;
import framework.databaseUtils.model.database.DatabaseUser;

import java.util.List;

public class UsersTable extends AbstractTable<DatabaseUser> {
    public UsersTable() {
        this(DatabaseConnectionUtils.createConnection());
    }

    @Override
    protected String getMainColumnName() {
        return "username";
    }

    public UsersTable(IDbConnection connection) {
        super(connection);
    }

    @Override
    public boolean isRowPresent(String id) {
        return !getRowsForId("id", id).isEmpty();
    }

    @Override
    public List<DatabaseUser> getRowsForId(String column, String id) {
        return getConnection().getRowsForId("users", column, id, DatabaseUser.class);
    }
}
