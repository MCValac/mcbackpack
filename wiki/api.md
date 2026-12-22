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

MCLibs is published to `https://maven.pkg.github.com/MCEngine/plugin-libs`. Add a second
`maven` block like the one above for it.

### 1.2 Declare the dependencies (`compileOnly`)

MCBackpack is present on the server at runtime, so you compile against it but do **not**
bundle/shade it — use the `compileOnly` configuration. The published coordinates are group
`io.github.mcvalac`:

```groovy
// build.gradle
dependencies {
    // MCBackpack — provided by the server at runtime, so compileOnly only.
    compileOnly 'io.github.mcvalac:mcbackpack-api:3.0.0'      // interfaces & models
    compileOnly 'io.github.mcvalac:mcbackpack-common:3.0.0'   // MCBackpackProvider + data layer
    compileOnly 'io.github.mcvalac:mcbackpack-bukkit:3.0.0'   // shared Bukkit implementation

    // MCLibs — Account, the owner type of the API, comes from here.
    compileOnly 'io.github.mcengine:plugin-libs-api:0.1.0'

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

> **Failures.** A future of a change (`create`, `setPwd`, `changePwd`, `save`, `setTexture`)
> completes exceptionally when the change was not stored. Handle that before you remove items
> or tell a player it worked. The other calls answer `null`, `false` or an empty list when the
> database cannot be read.

### 2.1 Create and open a backpack

```java
import io.github.mcvalac.mcbackpack.api.model.BackpackData;

String backpackUuid = java.util.UUID.randomUUID().toString();

// Create a new backpack record: a 27-slot backpack with the given head texture.
provider.create(backpackUuid, base64Texture, 27);

// Read it back.
provider.open(backpackUuid).thenAccept(data -> {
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
// bukkit module).
provider.save(backpackUuid, contentBase64).exceptionally(error -> {
    // Not stored: keep the items.
    return null;
});
```

### 2.3 Password protection

Passwords are hashed by the active backend (PBKDF2); the raw value is never stored. Remote
backends never return the stored hash — always verify through `checkPwd` rather than reading
`getPwdHash()` yourself.

```java
provider.setPwd(backpackUuid, rawPassword);                 // set, replacing any old one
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
MCLibs (`io.github.mcengine.mclibs.api.account`): always `player` + the player UUID. The
`(account_type, account_uuid)` pair stays in every contract, so other account types can
still be passed to the provider.

```java
import io.github.mcengine.mclibs.api.account.Account;

Account owner = Account.player(player.getUniqueId());

// Create a backpack owned by an account.
provider.create(backpackUuid, base64Texture, 27, owner);

// List an account's backpacks, oldest first.
provider.listByAccount(owner, 50).thenAccept(backpacks -> { /* BackpackData list */ });

// Record an owner on a backpack that has none yet (one created before 1.3.0).
provider.claim(backpackUuid, owner).thenAccept(claimed -> { /* true when recorded */ });
```

<details>
<summary><strong>Full <code>IMCBackpackProvider</code> method reference</strong></summary>

<details>
<summary><code>create(String uuid, String texture, int size)</code></summary>

- **Description**: Creates a new backpack record.
- **Return Type**: `CompletableFuture<Void>`
</details>

<details>
<summary><code>create(String uuid, String texture, int size, Account owner)</code></summary>

- **Description**: Creates a new backpack record owned by an account.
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
<summary><code>open(String uuid)</code></summary>

- **Description**: Loads a backpack.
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
<summary><code>save(String uuid, String contentBase64)</code></summary>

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

The `bukkit` module is the plugin itself. For an integrating plugin it holds:

- `io.github.mcvalac.mcbackpack.bukkit.util.InventorySerialization` — `toBase64` and
  `fromBase64` convert an `ItemStack[]` to and from the form stored by `save`/`open`.
- `io.github.mcvalac.mcbackpack.bukkit.integration.MCIdentitySupport` — the profession helper
  of the next section.

Head textures and scheduling come from [MCLibs](https://github.com/MCEngine/plugin-libs):
`SkullTextures` and `PlatformSchedulers` in `plugin-libs-bukkit`.

---

## 4. MCIdentity Integration

MCBackpack **soft-depends** on [MCIdentity](https://github.com/MCOriax/mcidentity). When
MCIdentity is installed, MCBackpack can read the profession the player is wearing; when it is
absent, everything runs unchanged. MCIdentity gives each player one character that wears one
profession at a time, so backpacks always belong to the player account
(`account_type = player`, the player UUID) whatever profession is worn. If MCIdentity is
installed but cannot answer (not ready, no profession worn, an incompatible release), the
helper returns empty.

### 4.1 How the dependency is declared

MCIdentity does not appear in MCBackpack's build at all. There is no `compileOnly` coordinate
for it — the only declaration is `softdepend` in the engine's `plugin.yml`:

```yaml
# platforms/engine/src/main/resources/plugin.yml
softdepend: [MCIdentity, MCAgents, MCMultiverse, MCRealm]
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
    // Synchronous, RAM-only: the profession the player is currently wearing.
    MCIdentitySupport.activeProfession(player).ifPresent(profession -> {
        // e.g. only let players wearing "merchant" create trade backpacks
    });
}
```

> `MCIdentitySupport` references no MCIdentity type at compile time, so it cannot throw
> `NoClassDefFoundError` when MCIdentity is absent — it simply returns empty. See the MCIdentity
> [`wiki/api.md`](https://github.com/MCOriax/mcidentity/blob/master/wiki/api.md) for the full
> profession contract.
