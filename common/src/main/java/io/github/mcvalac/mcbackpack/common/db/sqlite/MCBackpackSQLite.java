package io.github.mcvalac.mcbackpack.common.db.sqlite;

import com.zaxxer.hikari.HikariConfig;
import io.github.mcvalac.mcbackpack.common.db.sql.AbstractSqlBackpackDB;
import io.github.mcvalac.mcbackpack.common.db.sql.SqlDialect;

import java.io.File;

/**
 * Stores backpacks in a local SQLite file.
 */
public class MCBackpackSQLite extends AbstractSqlBackpackDB {

    /** Default database file name used when none is supplied. */
    private static final String DEFAULT_FILE_NAME = "mcbackpack.db";

    /**
     * Opens the default {@code mcbackpack.db} file.
     *
     * @param dataFolderPath The directory path where the database file should be stored.
     */
    public MCBackpackSQLite(String dataFolderPath) {
        this(dataFolderPath, DEFAULT_FILE_NAME);
    }

    /**
     * Opens a database file, creating it and its folder when they are missing.
     *
     * @param dataFolderPath The directory path where the database file should be stored.
     * @param fileName       The database file name inside {@code dataFolderPath}; falls back to
     *                       {@code mcbackpack.db} when null or blank.
     */
    public MCBackpackSQLite(String dataFolderPath, String fileName) {
        super(pool(dataFolderPath, fileName), SqlDialect.SQLITE);
    }

    private static HikariConfig pool(String dataFolderPath, String fileName) {
        File folder = new File(dataFolderPath);
        folder.mkdirs();
        File file = new File(folder, fileName == null || fileName.isBlank() ? DEFAULT_FILE_NAME : fileName.trim());

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:sqlite:" + file.getAbsolutePath());
        config.setDriverClassName("org.sqlite.JDBC");

        // CRITICAL: SQLite only supports one concurrent writer.
        // A pool size > 1 will cause "[SQLITE_BUSY] database is locked" errors.
        config.setMaximumPoolSize(1);
        config.setConnectionTestQuery("SELECT 1");
        // SQLite checks foreign keys only on connections that ask for it.
        config.setConnectionInitSql("PRAGMA foreign_keys = ON");

        // Optimizations for SQLite performance
        config.addDataSourceProperty("date_string_format", "yyyy-MM-dd HH:mm:ss");
        config.addDataSourceProperty("journal_mode", "WAL"); // Write-Ahead Logging
        config.addDataSourceProperty("synchronous", "NORMAL");
        return config;
    }
}
