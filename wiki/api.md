# Developer API Usage

[← Back to README](../README.md)

This guide explains how to integrate a **new custom plugin** with **MCBackpack**, and how
MCBackpack itself integrates with the optional **MCIdentityProfessions** dependency. The backpack system
is exposed through the pure-Java `api`/`common` modules and the shared `bukkit` module, all
published to GitHub Packages.

**Contents**

1. [Dependency Import](#1-dependency-import)
2. [API Usage](#2-api-usage)
3. [Bukkit Integration](#3-bukkit-integration)
4. [MCIdentityProfessions Integration](#4-mcidentityprofessions-integration)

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

MCLibs is published to `https://maven.pkg.github.com/MCEngine/mclibs`. Add a second
`maven` block like the one above for it.

### 1.2 Declare the dependencies (`compileOnly`)

MCBackpack is present on the server at runtime, so you compile against it but do **not**
bundle/shade it — use the `compileOnly` configuration. The published coordinates are group
`io.github.mcvalac`:

```groovy
// build.gradle
dependencies {
    // MCBackpack — provided by the server at runtime, so compileOnly only.
    compileOnly 'io.github.mcvalac:mcbackpack-api:4.10.0'      // models and the storage contract
    compileOnly 'io.github.mcvalac:mcbackpack-common:4.10.0'   // MCBackpackProvider + data layer
    compileOnly 'io.github.mcvalac:mcbackpack-bukkit:4.10.0'   // shared Bukkit implementation

    // MCLibs — Account, the owner type of the API, comes from here.
    compileOnly 'io.github.mcengine:mclibs-api:0.12.0'

    // Your own server platform API (example)
    compileOnly 'org.spigotmc:spigot-api:26.4-R0.1-SNAPSHOT'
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

All backpack data flows through `io.github.mcvalac.mcbackpack.common.MCBackpackProvider`,
the one API of the plugin. MCBackpack registers it with Bukkit's services manager:

```java
import io.github.mcvalac.mcbackpack.common.MCBackpackProvider;

MCBackpackProvider provider = getServer().getServicesManager().load(MCBackpackProvider.class);
if (provider == null) {
    // MCBackpack is not running.
    return;
}
```

> **Threading.** Every operation returns a `CompletableFuture<…>` and completes on an
> asynchronous thread. Do the backpack work inside the future's callbacks, but hop back to the
> server thread (Bukkit scheduler, or the region/global scheduler on Folia) before calling any
> thread-confined Bukkit API such as inventories or entities.

> **Failures.** A future of a change (`create`, `setPwd`, `edit`, `delete`, `setTexture`)
> completes exceptionally when the change was not stored. Handle that before you remove items
> or tell a player it worked. The other calls answer `null`, `false` or an empty list when the
> database cannot be read.

### 2.1 Create and open a backpack

```java
import io.github.mcvalac.mcbackpack.api.model.BackpackData;

String backpackUuid = java.util.UUID.randomUUID().toString();

// Create a new backpack record: a 27-slot backpack with the given head texture.
// A null owner means the first account that opens it claims it.
provider.create(backpackUuid, base64Texture, 27, null);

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

### 2.2 Change the contents

```java
// The backpack is locked while the function runs. StoredItems comes from MCLibs.
provider.edit(backpackUuid, stored -> {
    ItemStack[] items = Arrays.copyOf(StoredItems.decode(stored, 27), 27);
    items[0] = new ItemStack(Material.DIAMOND);
    return StoredItems.encode(items);
}).exceptionally(error -> {
    // Not stored: keep the items. The cause is a BackpackLockedException while the backpack is
    // open on any server.
    return null;
});
```

The function runs on a storage thread. When it throws, nothing changes. The text may have at most
`BackpackData.MAX_CONTENT_LENGTH` (16,000,000) characters.

### 2.3 Password protection

Passwords are hashed by the active backend (PBKDF2); the raw value is never stored. Remote
backends never return the stored hash — always verify through `checkPwd` rather than reading
`getPwdHash()` yourself.

```java
provider.setPwd(backpackUuid, rawPassword);                 // set, replacing any old one
provider.checkPwd(backpackUuid, rawInput).thenAccept(ok -> { /* true when correct */ });
provider.deletePwd(backpackUuid, rawInput)                  // remove; pass null to force (op)
        .thenAccept(removed -> { /* true when removed */ });
```

### 2.4 Update the texture

```java
provider.setTexture(backpackUuid, newBase64Texture);
```

### 2.5 Delete a backpack

```java
provider.delete(backpackUuid, data -> data.getContent() == null);
```

The second argument looks at the backpack under its lock and says whether it may go. The answer is `false` when it said no.
A backpack that is open on any server is not deleted. The item in the inventory of a player stays; take it yourself.

### 2.6 Owner accounts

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

The Javadoc of `MCBackpackProvider` describes every function. The [`skills/`](../skills)
folder has a complete example for each job.

`BackpackData` (package `io.github.mcvalac.mcbackpack.api.model`) is an immutable snapshot with
`getUuid()`, `getTexture()`, `getPwdHash()`, `getSize()`, `getContent()`, `isLocked()`, and
`getOwner()` (an `Optional<Account>`, empty until a backpack created before 1.3.0 is claimed).

---

## 3. Bukkit Integration

The `bukkit` module is the plugin itself. For an integrating plugin it holds:

- `io.github.mcvalac.mcbackpack.bukkit.integration.MCIdentitySupport` — the profession helper
  of the next section.

Head textures and scheduling come from [MCLibs](https://github.com/MCEngine/mclibs):
`SkullTextures`, `StoredItems` and `PlatformSchedulers` in `mclibs-bukkit`.

---

### Backpacks as items of other plugins

Other plugins can name a new backpack as `mcbackpack:backpack_27`, with 9, 18, 27, 36, 45 or 54 slots. MCPass uses it for
rewards. In code, `PluginItemLookup.create(server, "mcbackpack:backpack_27")` of MCLibs makes the item. Everyone who uses
one gets a backpack of their own. A backpack that was used already must not be copied, because every copy opens the same
contents; `PluginItemLookup.isUnique` tells.

## 4. MCIdentityProfessions Integration

MCBackpack **soft-depends** on [MCIdentityProfessions](https://github.com/MCOriax/mcidentity-professions). When
MCIdentityProfessions is installed, MCBackpack can read the profession the player is wearing; when it is
absent, everything runs unchanged. MCIdentity gives each player one character; MCIdentityProfessions lets it wear one
profession at a time, so backpacks always belong to the player account
(`account_type = player`, the player UUID) whatever profession is worn. If MCIdentityProfessions is
installed but cannot answer (not ready, no profession worn, an incompatible release), the
helper returns empty.

### 4.1 How the dependency is declared

MCIdentityProfessions does not appear in MCBackpack's build at all. There is no `compileOnly` coordinate
for it — the only declaration is `softdepend` in `plugin.yml`:

```yaml
# bukkit/src/main/resources/plugin.yml
softdepend: [MCIdentityProfessions, MCAgents, MCMultiverse, MCRealm]
```

The binding is resolved at runtime by `MCIdentityBridge`, which loads the provider class
through the MCIdentityProfessions plugin's own classloader and takes the service from Bukkit:

```java
ClassLoader loader = corePlugin.getClass().getClassLoader();
Class<?> provider = Class.forName("io.github.mcoriax.mcidentityprofessions.common.MCIdentityProfessionsProvider", false, loader);
Object service = Bukkit.getServicesManager().load(provider);
```

It needs MCIdentityProfessions 0.1.0 or newer. `softdepend` guarantees MCIdentityProfessions is loaded first when it
is installed. Two consequences follow:

- **MCIdentityProfessions' registry is never read.** The build resolves nothing from MCOriax's
  packages.
- **No recompile is needed when MCIdentityProfessions publishes a new release.** MCBackpack is not pinned
  to an MCIdentityProfessions version. If a future release removes or renames the members read here, the
  bridge logs a single explanatory warning and the integration returns no data, rather than
  failing the plugin.

### 4.2 Using the integration safely

Every method is safe to call whether or not MCIdentityProfessions is installed — each returns empty when
it is absent. `MCIdentityHook.isPresent()` remains available as a cheap up-front check when you
want to skip the work altogether:

```java
import io.github.mcvalac.mcbackpack.bukkit.integration.MCIdentityHook;
import io.github.mcvalac.mcbackpack.bukkit.integration.MCIdentitySupport;

// Optional: skip the block entirely when MCIdentityProfessions is not installed.
if (MCIdentityHook.isPresent()) {
    // Synchronous, RAM-only: the profession the player is currently wearing.
    MCIdentitySupport.activeProfession(player).ifPresent(profession -> {
        // e.g. only let players wearing "merchant" create trade backpacks
    });
}
```

> `MCIdentitySupport` references no MCIdentityProfessions type at compile time, so it cannot throw
> `NoClassDefFoundError` when MCIdentityProfessions is absent — it simply returns empty. See the MCIdentityProfessions
> [`wiki/api.md`](https://github.com/MCOriax/mcidentity-professions/blob/master/wiki/api.md) for the full
> profession contract.
