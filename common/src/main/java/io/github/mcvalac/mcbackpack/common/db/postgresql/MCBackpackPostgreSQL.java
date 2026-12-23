package io.github.mcvalac.mcbackpack.common.db.postgresql;

import com.zaxxer.hikari.HikariConfig;
import io.github.mcvalac.mcbackpack.common.db.sql.AbstractSqlBackpackDB;
import io.github.mcvalac.mcbackpack.common.db.sql.SqlDialect;

/**
 * Stores backpacks on a PostgreSQL server.
 */
public class MCBackpackPostgreSQL extends AbstractSqlBackpackDB {

    /**
     * Connects to the server.
     *
     * @param host     The database host address (e.g., "localhost").
     * @param port     The database port (e.g., "5432").
     * @param database The database name.
     * @param user     The database username.
     * @param password The database password.
     * @param useSsl   Whether to use SSL for the connection.
     */
    public MCBackpackPostgreSQL(String host, String port, String database, String user, String password, boolean useSsl) {
        super(pool(host, port, database, user, password, useSsl), SqlDialect.POSTGRESQL);
    }

    private static HikariConfig pool(String host, String port, String database, String user, String password,
                                     boolean useSsl) {
        // stringtype=unspecified lets the server type bound strings, so account_uuid binds
        // into the UUID columns of the shared accounts table like any other string.
        HikariConfig config = serverPool("jdbc:postgresql://" + host + ":" + port + "/" + database
                + "?sslmode=" + (useSsl ? "require" : "disable") + "&stringtype=unspecified", user, password);
        config.setDriverClassName("org.postgresql.Driver");
        return config;
    }
}
