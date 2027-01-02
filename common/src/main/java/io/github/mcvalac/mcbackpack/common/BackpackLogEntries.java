package io.github.mcvalac.mcbackpack.common;

import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.common.log.LogDraft;

/** Says what a change of a backpack writes to the log. */
public final class BackpackLogEntries {

    private BackpackLogEntries() {
    }

    /**
     * Describes a call of the storage.
     *
     * @param method    The function of the storage.
     * @param arguments What it was called with.
     * @param answer    What it answered; null when it answered nothing or failed.
     * @return What changed, or null when the call only reads.
     */
    public static LogDraft describe(String method, Object[] arguments, Object answer) {
        return switch (method) {
            case "create" -> owned("backpack.created", arguments[0], arguments.length > 3 ? arguments[3] : null).with("size", arguments[2]);
            case "claim" -> owned("backpack.claimed", arguments[0], arguments[1]).with("result", unless(answer, "refused"));
            case "lock" -> LogDraft.activity("backpack.opened").with("backpack", arguments[0])
                    .with("result", answer == null ? "missing" : null);
            // Items never go to the log, only that they were stored.
            case "save" -> LogDraft.activity("backpack.stored").with("backpack", arguments[0])
                    .with("result", unless(answer, "refused"));
            case "delete" -> LogDraft.audit("backpack.deleted").with("backpack", arguments[0])
                    .with("result", unless(answer, "refused"));
            case "setTexture" -> LogDraft.audit("backpack.texture_changed").with("backpack", arguments[0]);
            case "setPwd" -> LogDraft.audit("backpack.password_set").with("backpack", arguments[0]);
            case "checkPwd" -> LogDraft.audit("backpack.password_tried").with("backpack", arguments[0])
                    .with("result", unless(answer, "wrong"));
            case "deletePwd" -> LogDraft.audit("backpack.password_removed").with("backpack", arguments[0])
                    .with("result", unless(answer, "wrong"));
            default -> null;
        };
    }

    private static LogDraft owned(String type, Object backpack, Object owner) {
        LogDraft entry = LogDraft.activity(type).with("backpack", backpack);
        return owner == null ? entry : entry.account((Account) owner);
    }

    private static String unless(Object answer, String result) {
        return Boolean.FALSE.equals(answer) ? result : null;
    }
}
