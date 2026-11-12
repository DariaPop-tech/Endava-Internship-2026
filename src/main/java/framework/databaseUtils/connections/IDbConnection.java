package framework.databaseUtils.connections;

import java.util.List;

public interface IDbConnection {
    <T> List<T> getRowsForId(String tableName, String column, String id, Class<T> rowType);
}
