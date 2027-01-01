package io.github.mcoriax.mcidentityprofessions.common;

import java.util.Optional;
import java.util.UUID;

/** Stands in for the class MCIdentityProfessions registers: MCIdentityProfessions is not on the class path. */
public class MCIdentityProfessionsProvider {

    public Optional<String> getActiveProfession(UUID playerUuid) {
        return Optional.of("miner");
    }
}
