package dev.purifiedundead.blightedarmaments;

import com.mojang.authlib.GameProfile;
import dev.purifiedundead.keepsake.KeepsakeAura;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;

/** Run only in EleineOrbSmoke's disposable flat world. */
public final class HoundFormationSmoke {
    public static void run(ServerLevel level) {
        var owner = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "HoundProbe"));
        var spawn = level.getSharedSpawnPos();
        var home = new Vec3((spawn.getX() & ~15) + 8, 206, (spawn.getZ() & ~15) + 8);
        for (int x = -4; x <= 4; ++x)
            for (int z = -4; z <= 4; ++z)
                level.setBlock(BlockPos.containing(home).offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
        owner.setPos(home.add(3, 0, 0));
        var playerDog = SpiritWeapons.HOUND.get().create(level);
        var target = EntityType.ZOMBIE.create(level);
        try {
            int maiden = 1 << 3;
            var bounds = AABB.ofSize(home, 32, 32, 32);
            for (int mask : new int[] {maiden, maiden | 1, 0, maiden, -1}) {
                KeepsakeAura.tick(owner, home, mask);
                check(level.getEntitiesOfClass(CastleHound.class, bounds).isEmpty(), "relic spawned an entity");
            }

            // The player's own summon must still follow its original combat rules.
            playerDog.bind(owner);
            check(!playerDog.isSilent() && playerDog.caster == owner, "whistle dog changed");
            target.setPos(playerDog.position().add(0, 0, .8));
            check(level.addFreshEntity(target), "target spawn");
            float health = target.getHealth();
            KeepsakeAura.tick(owner, home, maiden);
            ++playerDog.tickCount;
            playerDog.tick();
            check(target.getHealth() < health, "whistle bite");
            KeepsakeAura.tick(owner, home, 0);
            check(!playerDog.isRemoved(), "relic removed whistle dog");
            System.out.println("HOUND_FORMATION_OK no relic entity, mixed slots and independent whistle bite");
        } finally {
            target.discard();
            KeepsakeAura.clear(owner);
            playerDog.discard();
        }
    }

    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError("Hound: " + label);
    }
}
