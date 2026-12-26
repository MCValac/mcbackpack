package io.github.mcvalac.mcbackpack.bukkit.session;

import io.github.mcengine.mclibs.common.settings.SettingsStore;
import io.github.mcengine.mclibs.common.settings.SettingsStoreException;

import java.util.Map;
import java.util.TreeMap;

/** The local database of MCLibs in memory, for one plugin. */
final class MemoryStore implements SettingsStore {

    final Map<String, String> texts = new TreeMap<>();
    boolean down;

    @Override
    public Map<String, String> read(String plugin) {
        check();
        return Map.copyOf(texts);
    }

    @Override
    public void write(String plugin, String path, String json) {
        check();
        texts.put(path, json);
    }

    @Override
    public void delete(String plugin, String path) {
        check();
        texts.remove(path);
    }

    private void check() {
        if (down) {
            throw new SettingsStoreException("down", null);
        }
    }
}
