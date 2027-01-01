package io.github.mcvalac.mcbackpack.bukkit;

/** Every setting of this plugin with its default. The database of MCLibs holds what differs. */
public final class DefaultSettings {

    /** YAML with a comment above each setting, which the AI reads. */
    public static final String YAML = """
        # Backpack data storage backend.
        # type: sqlite (default, zero configuration local file), mysql, postgresql,
        # mongodb, or central (the MCEngine central server configured below).
        database:
          type: sqlite
          sqlite:
            # File name inside the plugin data folder
            file: "mcbackpack.db"
          mysql:
            host: "localhost"
            port: 3306
            database: "mcbackpack"
            username: "root"
            password: "password"
            # The connection is encrypted when the server can. true also refuses a server
            # without a valid certificate for the host.
            ssl: false
          postgresql:
            host: "localhost"
            port: 5432
            database: "mcbackpack"
            username: "postgres"
            password: "password"
            # The connection is encrypted when the server can. true also refuses a server
            # without a valid certificate for the host.
            ssl: false
          mongodb:
            uri: "mongodb://localhost:27017"
            database: "mcbackpack"

        # Central server owning all backpack data, used when database.type is
        # "central". Every game server on the network points at the same
        # MCEngine/server-axum deployment, newer than version 1.0.0.
        central_server:
          # Base URL of the central server (no trailing slash). https, or http only to this machine.
          url: "https://server.com"
          # A key of the central server. Recommended: an issued key (mcc_...), one per game server, with
          # only the scope mcbackpack. It signs every request. The master key (MCCENTRAL_SERVER_API_KEY)
          # also works, but opens the data of every plugin.
          token: ""
          # HTTP request timeout in seconds
          timeout_seconds: 10
        """;

    private DefaultSettings() {
    }
}
