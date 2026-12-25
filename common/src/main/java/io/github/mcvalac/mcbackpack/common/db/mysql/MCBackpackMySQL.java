package io.github.mcvalac.mcbackpack.common.db.mysql;

import com.zaxxer.hikari.HikariConfig;
import io.github.mcengine.mclibs.common.MCLibsProvider;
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
     * @param port     The database port (e.g., 3306).
     * @param database The database name.
     * @param user     The database username.
     * @param password The database password.
     * @param verifyTls Whether to refuse a server without a valid certificate for the host.
     */
    public MCBackpackMySQL(String host, int port, String database, String user, String password, boolean verifyTls) {
        super(pool(host, port, database, user, password, verifyTls), SqlDialect.MYSQL);
    }

    private static HikariConfig pool(String host, int port, String database, String user, String password,
                                     boolean verifyTls) {
        HikariConfig config = serverPool(MCLibsProvider.mysqlUrl(host, port, database, verifyTls), user, password);
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        return config;
    }
}
