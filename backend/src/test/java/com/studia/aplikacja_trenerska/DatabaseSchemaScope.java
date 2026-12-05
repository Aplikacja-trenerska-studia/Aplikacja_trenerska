package com.studia.aplikacja_trenerska;

import java.sql.Connection;
import java.sql.SQLException;

/** Restore a borrowed connection before returning it to the shared test pool. */
final class DatabaseSchemaScope implements AutoCloseable {
    private final Connection connection;
    private final String previousSchema;

    private DatabaseSchemaScope(Connection connection, String schema) throws SQLException {
        this.connection = connection;
        this.previousSchema = connection.getSchema();
        connection.setSchema(schema);
    }

    static DatabaseSchemaScope use(Connection connection, String schema) throws SQLException {
        return new DatabaseSchemaScope(connection, schema);
    }

    @Override
    public void close() throws SQLException { connection.setSchema(previousSchema); }
}
