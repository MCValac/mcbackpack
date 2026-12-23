package io.github.mcvalac.mcbackpack.common;

import io.github.mcvalac.mcbackpack.api.model.BackpackData;
import io.github.mcvalac.mcbackpack.common.db.sqlite.MCBackpackSQLite;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class MCBackpackProviderTest {

    @TempDir
    Path folder;

    /** A server that stops closes the provider right after the last backpacks were saved. */
    @Test
    void closingWaitsForChangesStillRunning() {
        MCBackpackProvider provider = new MCBackpackProvider(new MCBackpackSQLite(folder.toString()));
        List<String> uuids = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            String uuid = UUID.randomUUID().toString();
            uuids.add(uuid);
            provider.create(uuid, "tex", 27);
        }
        provider.close();

        MCBackpackSQLite db = new MCBackpackSQLite(folder.toString());
        try {
            for (String uuid : uuids) {
                BackpackData data = db.open(uuid).join();
                assertNotNull(data);
                assertEquals(27, data.getSize());
            }
        } finally {
            db.close();
        }
    }
}
