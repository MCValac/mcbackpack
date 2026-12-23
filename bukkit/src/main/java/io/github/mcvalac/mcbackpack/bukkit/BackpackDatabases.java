package io.github.mcvalac.mcbackpack.bukkit;

import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import io.github.mcvalac.mcbackpack.common.central.MCBackpackCentral;
import io.github.mcvalac.mcbackpack.common.db.mongodb.MCBackpackMongoDB;
import io.github.mcvalac.mcbackpack.common.db.mysql.MCBackpackMySQL;
import io.github.mcvalac.mcbackpack.common.db.postgresql.MCBackpackPostgreSQL;
import io.github.mcvalac.mcbackpack.common.db.sqlite.MCBackpackSQLite;
import org.bukkit.configuration.ConfigurationSection;

import java.io.File;
import java.util.Locale;
import java.util.logging.Logger;

/**
 * Opens the database {@code database.type} names in {@code config.yml}.
 */
final class BackpackDatabases {

    private BackpackDatabases() {
    }

    /**
     * Opens the database.
     *
     * @param config     The configuration.
     * @param dataFolder Where the SQLite file lives.
     * @param logger     Hears which database is used.
     * @return The database; SQLite when the type is not known.
     */
    static IMCBackpackDB open(ConfigurationSection config, File dataFolder, Logger logger) {
        String type = config.getString("database.type", "sqlite").toLowerCase(Locale.ROOT);
        return switch (type) {
            case "central", "api" -> {
                logger.info("Using Central REST server...");
                yield new MCBackpackCentral(config.getString("central_server.url", ""),
                        config.getString("central_server.token", ""),
                        config.getInt("central_server.timeout_seconds", 10));
            }
            case "mysql", "mariadb" -> {
                logger.info("Using MySQL Database...");
                yield new MCBackpackMySQL(
                        config.getString("database.mysql.host", "localhost"),
                        String.valueOf(config.get("database.mysql.port", 3306)),
                        config.getString("database.mysql.database", "mcbackpack"),
                        config.getString("database.mysql.username", "root"),
                        config.getString("database.mysql.password", "mcbackpack"),
                        config.getBoolean("database.mysql.ssl", false));
            }
            case "postgresql", "postgres" -> {
                logger.info("Using PostgreSQL Database...");
                yield new MCBackpackPostgreSQL(
                        config.getString("database.postgresql.host", "localhost"),
                        String.valueOf(config.get("database.postgresql.port", 5432)),
                        config.getString("database.postgresql.database", "mcbackpack"),
                        config.getString("database.postgresql.username", "postgres"),
                        config.getString("database.postgresql.password", "mcbackpack"),
                        config.getBoolean("database.postgresql.ssl", false));
            }
            case "mongodb", "mongo" -> {
                logger.info("Using MongoDB Database...");
                yield new MCBackpackMongoDB(config.getString("database.mongodb.uri", "mongodb://localhost:27017"),
                        config.getString("database.mongodb.database", "mcbackpack"));
            }
            default -> {
                logger.info("Using SQLite Database...");
                yield new MCBackpackSQLite(dataFolder.getPath(),
                        config.getString("database.sqlite.file", "mcbackpack.db"));
            }
        };
    }
}
