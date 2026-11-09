package framework.databaseUtils.tables;

import framework.databaseUtils.AbstractTable;
import framework.databaseUtils.DatabaseConnectionUtils;
import framework.databaseUtils.connections.IDbConnection;
import framework.databaseUtils.model.database.DatabaseNotification;

import java.util.List;

public class NotificationTable extends AbstractTable<DatabaseNotification> {
    public NotificationTable() {
        this(DatabaseConnectionUtils.createConnection());
    }

    public NotificationTable(IDbConnection connection) {
        super(connection);
    }

    @Override
    public boolean isRowPresent(String id) {
        return !getRowsForId("id", id).isEmpty();
    }

    @Override
    public List<DatabaseNotification> getRowsForId(String column, String id) {
        return getConnection().getRowsForId("notifications", column, id, DatabaseNotification.class);
    }
}
