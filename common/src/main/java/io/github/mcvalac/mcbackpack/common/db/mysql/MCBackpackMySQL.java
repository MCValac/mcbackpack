package io.github.mcvalac.mcbackpack.common.db.mysql;

import com.zaxxer.hikari.HikariConfig;
import io.github.mcvalac.mcbackpack.common.db.sql.AbstractSqlBackpackDB;
import io.github.mcvalac.mcbackpack.common.db.sql.SqlDialect;

/**
 * Stores backpacks on a MySQL or MariaDB server.
 */
public class MCBackpackMySQL extends AbstractSqlBackpackDB {

    /**
     * Connects to the server.
     *
     * @param host     The database host address (e.g., "localhost").
     * @param port     The database port (e.g., "3306").
     * @param database The database name.
     * @param user     The database username.
     * @param password The database password.
     * @param useSsl   Whether to use SSL for the connection.
     */
    public MCBackpackMySQL(String host, String port, String database, String user, String password, boolean useSsl) {
        super(pool(host, port, database, user, password, useSsl), SqlDialect.MYSQL);
    }

    private static HikariConfig pool(String host, String port, String database, String user, String password,
                                     boolean useSsl) {
        HikariConfig config = serverPool("jdbc:mysql://" + host + ":" + port + "/" + database + "?useSSL=" + useSsl,
                user, password);
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        return config;
    }
}
