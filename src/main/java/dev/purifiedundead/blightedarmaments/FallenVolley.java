package dev.purifiedundead.blightedarmaments;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;

/** Shared by the arrows of one full draw only. Never retains living entities or enters a save. */
public final class FallenVolley {
    public interface Carrier {
        void purifiedUndead$joinVolley(FallenVolley volley);
    }

    private final Map<Integer, Long> hits = new HashMap<>();

    FallenVolley() {}

    void attach(AbstractArrow arrow) {
        ((Carrier) arrow).purifiedUndead$joinVolley(this);
    }

    public boolean hit(Entity target, BooleanSupplier vanilla) {
        int id = target.getId();
        long now = target.level().getGameTime();
        Long previous = hits.get(id);
        int cooldown = target.invulnerableTime;
        // Only a confirmed hit by a sibling arrow can open this window. First hits,
        // shield blocks, cancellations and other bows still go through the usual checks.
        boolean sibling = previous != null && now - previous < 10 && cooldown > 10;
        if (sibling) target.invulnerableTime = 0;
        try {
            boolean accepted = vanilla.getAsBoolean();
            if (accepted) hits.put(id, now);
            return accepted;
        } finally {
            if (sibling) target.invulnerableTime = Math.max(cooldown, target.invulnerableTime);
        }
    }
}
