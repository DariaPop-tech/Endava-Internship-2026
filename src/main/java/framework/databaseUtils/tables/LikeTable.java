package framework.databaseUtils.tables;

import framework.databaseUtils.AbstractTable;
import framework.databaseUtils.DatabaseConnectionUtils;
import framework.databaseUtils.connections.IDbConnection;
import framework.databaseUtils.model.database.DatabaseLike;

import java.util.List;

public class LikeTable extends AbstractTable<DatabaseLike> {
    public LikeTable() {
        this(DatabaseConnectionUtils.createConnection());
    }

    public LikeTable(IDbConnection connection) {
        super(connection);
    }

    @Override
    public boolean isRowPresent(String id) {
        return !getRowsForId("id", id).isEmpty();
    }

    @Override
    public List<DatabaseLike> getRowsForId(String column, String id) {
        return getConnection().getRowsForId("likes", column, id, DatabaseLike.class);
    }
}
