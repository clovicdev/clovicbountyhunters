package me.clovic.bountyhunter.model;

import java.util.Objects;
import java.util.UUID;

public final class KillCooldownKey {
    private final UUID hunterId;
    private final UUID victimId;

    public KillCooldownKey(UUID hunterId, UUID victimId) {
        this.hunterId = Objects.requireNonNull(hunterId, "hunterId");
        this.victimId = Objects.requireNonNull(victimId, "victimId");
    }

    public UUID hunterId() {
        return hunterId;
    }

    public UUID victimId() {
        return victimId;
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof KillCooldownKey other)) {
            return false;
        }
        return hunterId.equals(other.hunterId) && victimId.equals(other.victimId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(hunterId, victimId);
    }
}
