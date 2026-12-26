package dev.purifiedundead.blightedarmaments;

import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Secondary formation with no references to the character, its renderer or its movement states.
 *  The caller owns this pair independently of the player's normal summons. */
public final class SpiritRetinue {
    private MerchantRaven raven;
    private CastleHound hound;
    private long retryRaven, retryHound;

    public void follow(ServerPlayer player, Vec3 center, boolean bird, boolean dog, Supplier<ItemStack> bell) {
        follow(player, center, player.getYRot(), bird, dog, bell);
    }

    public void follow(ServerPlayer player, Vec3 center, float yaw, boolean bird, boolean dog, Supplier<ItemStack> bell) {
        var level = player.serverLevel();
        long now = level.getGameTime();
        if (raven != null && (!bird || !raven.isAlive() || raven.level() != level)) {
            raven.discard();
            raven = null;
        }
        if (hound != null && (!dog || !hound.isAlive() || hound.level() != level)) {
            hound.discard();
            hound = null;
        }
        if (raven != null) {
            raven.centerOn(center, yaw);
            if (raven.distanceToSqr(center) > 16 * 16) raven.anchor(player);
        } else if (bird && now >= retryRaven) {
            retryRaven = now + 20;
            MerchantRaven next = SpiritWeapons.RAVEN.get().create(level);
            if (next != null) {
                next.centerOn(center, yaw);
                next.bind(player, bell.get());
                if (level.addFreshEntity(next) && next.isAlive()) raven = next;
            }
        }
        if (hound != null) {
            hound.centerOn(center);
            if (hound.distanceToSqr(center) > 32 * 32) hound.recall(player);
        } else if (dog && now >= retryHound) {
            retryHound = now + 20;
            CastleHound next = SpiritWeapons.HOUND.get().create(level);
            if (next != null) {
                next.centerOn(center);
                next.bind(player);
                if (level.addFreshEntity(next) && next.isAlive()) hound = next;
            }
        }
    }

    public void clear() {
        if (raven != null) raven.discard();
        if (hound != null) hound.discard();
        raven = null;
        hound = null;
    }
}
