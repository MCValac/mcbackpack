package io.github.mcvalac.mcbackpack.common;

import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.common.log.PluginLog;
import io.github.mcvalac.mcbackpack.api.db.IMCBackpackDB;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Checks which changes reach the log, and that nothing secret does. */
class BackpackLogEntriesTest {

    private static final UUID PLAYER = new UUID(0, 1);

    private final List<String> written = new ArrayList<>();
    private final IMCBackpackDB storage = PluginLog.to(this::write).observe(IMCBackpackDB.class, fake(), BackpackLogEntries::describe);
    private Object answer;

    @Test
    void changesAreWrittenAndReadsAreNot() {
        storage.create("b1", "SECRET", 27, Account.player(PLAYER));
        storage.create("b2", "SECRET", 27);
        answer = false;
        storage.claim("b2", Account.player(PLAYER));
        answer = null;
        storage.lock("b1", "server");
        answer = true;
        storage.save("b1", "SECRET", "server");
        answer = null;
        storage.setTexture("b1", "SECRET");
        storage.setPwd("b1", "SECRET");
        answer = false;
        storage.checkPwd("b1", "SECRET");
        answer = true;
        storage.checkPwd("b1", "SECRET");
        storage.deletePwd("b1", "SECRET");
        storage.delete("b1", "server");
        storage.renew("b1", "server");

        assertEquals(String.join("\n",
            "backpack.created player {backpack=b1, size=27, result=done}",
            "backpack.created {backpack=b2, size=27, result=done}",
            "backpack.claimed player {backpack=b2, result=refused}",
            "backpack.opened {backpack=b1, result=missing}",
            "backpack.stored {backpack=b1, result=done}",
            "backpack.texture_changed {backpack=b1, result=done}",
            "backpack.password_set {backpack=b1, result=done}",
            "backpack.password_tried {backpack=b1, result=wrong}",
            "backpack.password_tried {backpack=b1, result=done}",
            "backpack.password_removed {backpack=b1, result=done}",
            "backpack.deleted {backpack=b1, result=done}"), String.join("\n", written));
    }

    /** A storage that answers every call with {@link #answer}. */
    private IMCBackpackDB fake() {
        return (IMCBackpackDB) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{IMCBackpackDB.class},
            (proxy, method, arguments) -> method.getReturnType() == CompletableFuture.class
                ? CompletableFuture.completedFuture(answer) : answer);
    }

    private void write(LogEntry entry) {
        String player = PLAYER.equals(entry.playerId()) ? " player" : "";
        written.add(entry.type() + player + " " + entry.attributes());
    }
}
