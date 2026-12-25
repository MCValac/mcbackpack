package io.github.mcvalac.mcbackpack.bukkit.session;

/**
 * Contents of a closed backpack that the storage did not confirm yet.
 *
 * @param uuid     The backpack.
 * @param holder   Who held its lock when it was closed. Only while that lock is not taken over are these the
 *                 newest contents.
 * @param contents The contents as they are stored.
 */
record UnsavedContents(String uuid, String holder, String contents) {
}
