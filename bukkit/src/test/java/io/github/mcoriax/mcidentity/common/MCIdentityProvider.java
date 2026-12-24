package io.github.mcoriax.mcidentity.common;

import java.util.Optional;
import java.util.UUID;

/** Stands in for the class MCIdentity 7.0.0 registers: MCIdentity is not on the class path. */
public class MCIdentityProvider {

    public Optional<String> getActiveProfession(UUID playerUuid) {
        return Optional.of("miner");
    }
}
