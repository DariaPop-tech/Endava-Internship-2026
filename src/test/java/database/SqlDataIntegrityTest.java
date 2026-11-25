package database;

import framework.sqlDatabase.support.DualDatabase;
import framework.sqlDatabase.utils.RowComparisonUtils;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Data checks executed against both databases: content parity, unique keys and referential integrity.
 */
@Tag("database")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DisplayName("JSON and SQLite data integrity validation")
class SqlDataIntegrityTest {

    private DualDatabase db;

    static List<String> tables() {
        return DualDatabase.TABLES;
    }

    /** child table, reference column, parent table */
    static Stream<Arguments> references() {
        return Stream.of(
                Arguments.of("bankaccounts", "userId", "users"),
                Arguments.of("contacts", "userId", "users"),
                Arguments.of("contacts", "contactUserId", "users"),
                Arguments.of("transactions", "senderId", "users"),
                Arguments.of("transactions", "receiverId", "users"),
                Arguments.of("likes", "userId", "users"),
                Arguments.of("likes", "transactionId", "transactions"),
                Arguments.of("comments", "userId", "users"),
                Arguments.of("comments", "transactionId", "transactions"),
                Arguments.of("notifications", "userId", "users"),
                Arguments.of("notifications", "transactionId", "transactions"),
                Arguments.of("notifications", "likeId", "likes"),
                Arguments.of("notifications", "commentId", "comments"),
                Arguments.of("banktransfers", "userId", "users"),
                Arguments.of("banktransfers", "transactionId", "transactions"));
    }

    @BeforeAll
    void connect() {
        db = new DualDatabase();
    }

    @AfterAll
    void disconnect() {
        db.close();
    }

    @ParameterizedTest(name = "{0}: every row has the same values in JSON and SQLite")
    @MethodSource("tables")
    void tableContentIsIdenticalInBothDatabases(String table) {
        db.awaitTableInSync(table);
    }

    @ParameterizedTest(name = "{0}: ids are unique in JSON and SQLite")
    @MethodSource("tables")
    void idsAreUniqueInBothDatabases(String table) {
        List<Object> jsonIds = db.jsonRows(table).stream().map(row -> row.get("id")).collect(Collectors.toList());
        List<Object> sqlIds = db.sqlRows(table).stream().map(row -> row.get("id")).collect(Collectors.toList());

        assertThat(jsonIds).as("ids in JSON collection %s", table).doesNotHaveDuplicates().doesNotContainNull();
        assertThat(sqlIds).as("ids in SQLite table %s", table).doesNotHaveDuplicates().doesNotContainNull();
    }

    @ParameterizedTest(name = "{0}.{1} -> {2}: no orphaned references in JSON or SQLite")
    @MethodSource("references")
    void referencesPointToExistingRowsInBothDatabases(String childTable, String column, String parentTable)
            throws SQLException {
        Set<Object> parentIds = db.jsonRows(parentTable).stream()
                .map(row -> row.get("id"))
                .collect(Collectors.toCollection(HashSet::new));
        long jsonOrphans = db.jsonRows(childTable).stream()
                .map(row -> row.get(column))
                .filter(value -> value != null && !value.toString().isEmpty())
                .filter(value -> !parentIds.contains(value))
                .count();
        long sqlOrphans = db.sql().countOrphans(childTable, column, parentTable, "id");

        assertThat(jsonOrphans).as("JSON: %s.%s without a matching %s", childTable, column, parentTable).isZero();
        assertThat(sqlOrphans).as("SQLite: %s.%s without a matching %s", childTable, column, parentTable).isZero();
    }

    @Test
    @DisplayName("Every notification refers to exactly one kind (payment status, like or comment) in both databases")
    void notificationsHaveExactlyOneKindInBothDatabases() {
        for (List<Map<String, Object>> rows : List.of(db.jsonRows("notifications"), db.sqlRows("notifications"))) {
            for (Map<String, Object> notification : rows) {
                long kinds = Stream.of("status", "likeId", "commentId")
                        .filter(field -> notification.get(field) != null && !notification.get(field).toString().isEmpty())
                        .count();
                assertThat(kinds).as("kinds set on notification %s", notification.get("id")).isEqualTo(1);
            }
        }
    }

    @Test
    @DisplayName("Boolean fields only contain true/false in JSON and 0/1 in SQLite")
    void booleanFieldsAreConsistent() {
        for (String[] field : new String[][]{{"bankaccounts", "isDeleted"}, {"notifications", "isRead"}}) {
            assertThat(db.jsonRows(field[0]))
                    .as("JSON %s.%s", field[0], field[1])
                    .allSatisfy(row -> assertThat(row.get(field[1])).isInstanceOf(Boolean.class));
            assertThat(db.sqlRows(field[0]))
                    .as("SQLite %s.%s", field[0], field[1])
                    .allSatisfy(row -> assertThat(RowComparisonUtils.canonical(row.get(field[1]))).isIn("0", "1"));
        }
    }
}
