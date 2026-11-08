# Developer API Usage

[← Back to README](../README.md)

This guide explains how to integrate a **new custom plugin** with **MCBackpack**, and how
MCBackpack itself integrates with the optional **MCIdentity** dependency. The backpack system
is exposed through the pure-Java `api`/`common` modules and the shared `bukkit` module, all
published to GitHub Packages.

**Contents**

1. [Dependency Import](#1-dependency-import)
2. [API Usage](#2-api-usage)
3. [Bukkit Integration](#3-bukkit-integration)
4. [MCIdentity Integration](#4-mcidentity-integration)

---

## 1. Dependency Import

MCBackpack's library modules are published to the **GitHub Packages** Maven registry for the
repository `MCValac/mcbackpack`. GitHub Packages **always requires authentication**, even to
read public packages, so consumers must supply a GitHub username and a Personal Access Token
(classic) that has the `read:packages` scope.

### 1.1 Configure the repository and credentials

Never hard-code credentials in `build.gradle`. Read them from environment variables or from
your **`~/.gradle/gradle.properties`** (outside the project):

```properties
# ~/.gradle/gradle.properties
gpr.user=your-github-username
gpr.key=ghp_your_personal_access_token_with_read_packages
```

```groovy
// build.gradle
repositories {
    mavenCentral()

    maven {
        name = "MCBackpackGitHubPackages"
        url = "https://maven.pkg.github.com/MCValac/mcbackpack"
        credentials {
            // Falls back to the GITHUB_ACTOR / GITHUB_TOKEN env vars in CI.
            username = project.findProperty("gpr.user") ?: System.getenv("GITHUB_ACTOR")
            password = project.findProperty("gpr.key")  ?: System.getenv("GITHUB_TOKEN")
        }
    }
}
```

### 1.2 Declare the dependencies (`compileOnly`)

MCBackpack is present on the server at runtime, so you compile against it but do **not**
bundle/shade it — use the `compileOnly` configuration. The published coordinates are group
`io.github.mcvalac`:

```groovy
// build.gradle
dependencies {
    // MCBackpack — provided by the server at runtime, so compileOnly only.
    compileOnly 'io.github.mcvalac:mcbackpack-api:1.2.0'      // interfaces & models
    compileOnly 'io.github.mcvalac:mcbackpack-common:1.2.0'   // MCBackpackProvider + data layer
    compileOnly 'io.github.mcvalac:mcbackpack-bukkit:1.2.0'   // shared Bukkit implementation

    // Your own server platform API (example)
    compileOnly 'org.spigotmc:spigot-api:1.20.1-R0.1-SNAPSHOT'
}
```

> Each module sets `archivesName` to `mcbackpack-<module>`, and Gradle's `maven-publish`
> plugin derives the published **artifactId** from it. So both the jar file names and the
> resolvable Maven artifactIds are `mcbackpack-api`, `mcbackpack-common`, and
> `mcbackpack-bukkit` — the bare module names `api`, `common`, and `bukkit` will not resolve.

### 1.3 Load order

So MCBackpack initializes before your plugin, declare it as a dependency in your own
`plugin.yml`:

```yaml
name: MyPlugin
main: com.example.MyPlugin
version: 1.0.0
api-version: '1.20'
depend: [MCBackpack]        # use softdepend if MCBackpack is optional
```

---

## 2. API Usage

All backpack data flows through `io.github.mcvalac.mcbackpack.common.MCBackpackProvider`, a
singleton created by MCBackpack when its database comes up. Retrieve it via the static
accessor:

```java
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;
import io.github.mcvalac.mcbackpack.api.IMCBackpackProvider;

IMCBackpackProvider provider = MCBackpackProvider.getProvider();
if (provider == null) {
    // MCBackpack has no database configured yet — do not touch the API.
    return;
}
```

> **Threading.** Every operation returns a `CompletableFuture<…>` and completes on an
> asynchronous thread. Do the backpack work inside the future's callbacks, but hop back to the
> server thread (Bukkit scheduler, or the region/global scheduler on Folia) before calling any
> thread-confined Bukkit API such as inventories or entities.

### 2.1 Create and open a backpack

```java
import io.github.mcvalac.mcbackpack.api.model.BackpackData;

String backpackUuid = java.util.UUID.randomUUID().toString();

// Create a new backpack record: a 27-slot backpack with the given head texture.
provider.create(backpackUuid, base64Texture, 27);

// Read it back. The player-tracked overload lets locking backends record the actor.
provider.open(backpackUuid, player.getUniqueId().toString()).thenAccept(data -> {
    if (data == null) {
        return;                          // no such backpack
    }
    int size = data.getSize();
    String contents = data.getContent(); // Base64 serialized inventory, or null when empty
    boolean locked = data.isLocked();    // true when password-protected
});
```

### 2.2 Persist inventory contents

```java
// contentBase64 is a Base64-serialized ItemStack[] (see InventorySerialization in the
// bukkit module). The player-tracked overload authorizes the write on locking backends.
provider.save(backpackUuid, contentBase64, player.getUniqueId().toString());
```

### 2.3 Password protection

Passwords are hashed by the active backend (PBKDF2); the raw value is never stored. Remote
backends never return the stored hash — always verify through `checkPwd` rather than reading
`getPwdHash()` yourself.

```java
provider.setPwd(backpackUuid, rawPassword);                 // set (fails silently if already set)
provider.checkPwd(backpackUuid, rawInput).thenAccept(ok -> { /* true when correct */ });
provider.changePwd(backpackUuid, newRawPassword);           // replace
provider.deletePwd(backpackUuid, rawInput)                  // remove; pass null to force (op)
        .thenAccept(removed -> { /* true when removed */ });
```

### 2.4 Update the texture

```java
provider.setTexture(backpackUuid, newBase64Texture);
```

### 2.5 Owner accounts

Every backpack records the account that owns it, as an `Account(type, uuid)` from
`io.github.mcvalac.mcbackpack.api.model`: `identity` + the active identity UUID when
MCIdentity is bound, otherwise `player` + the player UUID.

```java
import io.github.mcvalac.mcbackpack.api.model.Account;

Account owner = Account.player(player.getUniqueId());

// Create a backpack owned by an account.
provider.create(backpackUuid, base64Texture, 27, owner);

// List an account's backpacks, oldest first.
provider.listByAccount(owner, 50).thenAccept(backpacks -> { /* BackpackData list */ });

// Record an owner on a backpack that has none yet (one created before 1.3.0).
provider.claim(backpackUuid, owner).thenAccept(claimed -> { /* true when recorded */ });
```

Inside MCBackpack's own plugin, `AbstractMCBackpackPlugin#getAccounts()` returns the
`PlayerAccounts` resolver that picks the right account for a player.

<details>
<summary><strong>Full <code>IMCBackpackProvider</code> method reference</strong></summary>

<details>
<summary><code>create(String uuid, String texture, int size)</code></summary>

- **Description**: Creates a new backpack record.
- **Return Type**: `CompletableFuture<Void>`
</details>

<details>
<summary><code>create(String uuid, String texture, int size, Account owner)</code></summary>

- **Description**: Creates a new backpack record owned by an account. The default implementation ignores the owner, so a backend written for 1.2.0 still compiles.
- **Return Type**: `CompletableFuture<Void>`
</details>

<details>
<summary><code>claim(String uuid, Account owner)</code></summary>

- **Description**: Records the owner on a backpack that has none; a backpack that already has an owner is left as it is.
- **Return Type**: `CompletableFuture<Boolean>` (true when the owner was recorded)
</details>

<details>
<summary><code>listByAccount(Account owner, int limit)</code></summary>

- **Description**: Lists up to `limit` backpacks the account owns, oldest first.
- **Return Type**: `CompletableFuture<List<BackpackData>>`
</details>

<details>
<summary><code>open(String uuid)</code> / <code>open(String uuid, String playerUuid)</code></summary>

- **Description**: Loads a backpack. The player-tracked overload passes the acting player's UUID to backends that track locks/logs; the single-argument form delegates with a null player.
- **Return Type**: `CompletableFuture<BackpackData>` (null when not found)
</details>

<details>
<summary><code>setPwd(String uuid, String rawPassword)</code></summary>

- **Description**: Sets the password for a backpack (the backend hashes it).
- **Return Type**: `CompletableFuture<Void>`
</details>

<details>
<summary><code>checkPwd(String uuid, String rawInput)</code></summary>

- **Description**: Verifies raw input against the stored password via the active backend.
- **Return Type**: `CompletableFuture<Boolean>`
</details>

<details>
<summary><code>changePwd(String uuid, String newRawPassword)</code></summary>

- **Description**: Replaces the stored password with a new one.
- **Return Type**: `CompletableFuture<Void>`
</details>

<details>
<summary><code>deletePwd(String uuid, String rawInput)</code></summary>

- **Description**: Removes password protection when the input matches; pass `null` to force removal (admin path).
- **Return Type**: `CompletableFuture<Boolean>`
</details>

<details>
<summary><code>save(String uuid, String contentBase64)</code> / <code>save(String uuid, String contentBase64, String playerUuid)</code></summary>

- **Description**: Persists the serialized inventory contents.
- **Return Type**: `CompletableFuture<Void>`
</details>

<details>
<summary><code>setTexture(String uuid, String texture)</code></summary>

- **Description**: Updates the backpack's Base64 head texture.
- **Return Type**: `CompletableFuture<Void>`
</details>

<details>
<summary><code>close()</code></summary>

- **Description**: Shuts down the provider and its underlying database connection.
- **Return Type**: `void`
</details>

</details>

`BackpackData` (package `io.github.mcvalac.mcbackpack.api.model`) is an immutable snapshot with
`getUuid()`, `getTexture()`, `getPwdHash()`, `getSize()`, `getContent()`, `isLocked()`, and
`getOwner()` (an `Optional<Account>`, empty until a backpack created before 1.3.0 is claimed).

---

## 3. Bukkit Integration

The `bukkit` module holds MCBackpack's shared, platform-independent implementation. The most
useful pieces for an integrating plugin are:

- `io.github.mcvalac.mcbackpack.bukkit.util.InventorySerialization` — convert an
  `ItemStack[]` to/from the Base64 form stored by `save`/`open`.
- `io.github.mcvalac.mcbackpack.bukkit.util.SkullTextures` — apply a Base64 Mojang texture to a
  `SkullMeta` using the plain Spigot profile API.
- `io.github.mcvalac.mcbackpack.bukkit.scheduler.Schedulers` — the platform-agnostic scheduler
  (`runForEntity`, `runAsync`, `runAsyncAtFixedRate`) installed by the plugin at enable, so
  shared code stays correct on Spigot, Paper, and Folia.

Each platform entry point extends
`io.github.mcvalac.mcbackpack.bukkit.AbstractMCBackpackPlugin`, which wires the database,
provider, listeners, and the `/bp` command; a platform module only supplies its
`PlatformScheduler`.

---

## 4. MCIdentity Integration

MCBackpack **soft-depends** on [MCIdentity](https://github.com/MCOriax/mcidentity). When
MCIdentity is installed, a new backpack belongs to its creator's active identity
(`account_type = identity`) and MCBackpack can read the player's active profession; when it is
absent, backpacks belong to player accounts (`account_type = player`) and everything else runs
unchanged. If MCIdentity is installed but cannot answer (not ready, no identity equipped, an
incompatible release), the player account is used.

### 4.1 How the dependency is declared

MCIdentity does not appear in MCBackpack's build at all. There is no `compileOnly` coordinate
for it — the only declaration is `softdepend` in the engine's `plugin.yml`:

```yaml
# platforms/engine/src/main/resources/plugin.yml
softdepend: [MCIdentity, MCAgents]
```

The binding is resolved at runtime by `MCIdentityBridge`, which looks the provider up
reflectively through the MCIdentity plugin's own classloader:

```java
ClassLoader loader = corePlugin.getClass().getClassLoader();
Class<?> provider = Class.forName("io.github.mcoriax.mcidentity.common.MCIdentityProvider", false, loader);
```

`softdepend` guarantees MCIdentity is loaded first when it is installed, which makes its classes
reachable from that classloader. Two consequences follow:

- **MCIdentity's registry is never read.** The build resolves nothing from MCOriax's
  packages.
- **No recompile is needed when MCIdentity publishes a new release.** MCBackpack is not pinned
  to an MCIdentity version. If a future release removes or renames the members read here, the
  bridge logs a single explanatory warning and the integration returns no data, rather than
  failing the plugin.

### 4.2 Using the integration safely

Every method is safe to call whether or not MCIdentity is installed — each returns empty when
it is absent. `MCIdentityHook.isPresent()` remains available as a cheap up-front check when you
want to skip the work altogether:

```java
import io.github.mcvalac.mcbackpack.bukkit.integration.MCIdentityHook;
import io.github.mcvalac.mcbackpack.bukkit.integration.MCIdentitySupport;

// Optional: skip the block entirely when MCIdentity is not installed.
if (MCIdentityHook.isPresent()) {
    // Synchronous, RAM-only: the profession the player is currently playing as.
    MCIdentitySupport.activeProfession(player).ifPresent(profession -> {
        // e.g. only let "merchant" identities create trade backpacks
    });

    // Asynchronous: the active identity UUID (see the MCIdentity API — each identity is a
    // separate account, so scope per-identity data by this UUID, never the player UUID).
    MCIdentitySupport.activeIdentity(player).thenAccept(optIdentity ->
        optIdentity.ifPresent(identityUuid -> { /* scope backpacks per identity */ }));
}
```

> `MCIdentitySupport` references no MCIdentity type at compile time, so it cannot throw
> `NoClassDefFoundError` when MCIdentity is absent — it simply returns empty. See the MCIdentity
> [`wiki/api.md`](https://github.com/MCOriax/mcidentity/blob/master/wiki/api.md) for the full
> identity contract.
