package org.openats.infrastructure.security;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openats.infrastructure.config.DatabaseContract;

import static org.junit.jupiter.api.Assertions.assertThrows;

class DatabaseContractTest {
    @Test
    void checkIsReadOnlyAndRequiresCurrentStructureAndPrivileges(@TempDir Path directory) throws Exception {
        try (var postgres = new IsolatedPostgres(directory);
             var connection = postgres.start().getConnection()) {
            connection.setReadOnly(true);
            DatabaseContract.verify(connection);
            connection.setReadOnly(false);
            connection.setAutoCommit(false);
            reject(connection, "ALTER TABLE t_transfer_batch RENAME TO removed");
            reject(connection, "ALTER TABLE t_candidate DISABLE TRIGGER recovery_fact");
            reject(connection, "DROP INDEX uq_current_visit");
            reject(connection, "DELETE FROM t_recovery_change WHERE position=0");
            try (var statement = connection.createStatement()) {
                statement.execute("CREATE ROLE fixture_app");
                statement.execute("GRANT SELECT,INSERT,UPDATE,DELETE ON ALL TABLES IN SCHEMA public TO fixture_app");
                statement.execute("GRANT USAGE ON ALL SEQUENCES IN SCHEMA public TO fixture_app");
                statement.execute("SET LOCAL ROLE fixture_app");
                DatabaseContract.verify(connection);
                statement.execute("RESET ROLE");
                statement.execute("REVOKE UPDATE ON t_application FROM fixture_app");
                reject(connection, "SET LOCAL ROLE fixture_app");
            }
            DatabaseContract.verify(connection);
        }
    }

    private void reject(Connection connection, String change) throws SQLException {
        try (var statement = connection.createStatement()) {
            statement.execute(change);
            assertThrows(SQLException.class, () -> DatabaseContract.verify(connection));
        } finally {
            connection.rollback();
        }
    }
}
