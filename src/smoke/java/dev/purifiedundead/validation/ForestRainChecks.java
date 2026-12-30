package dev.purifiedundead.validation;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import dev.purifiedundead.api.PurifiedUndeadScripts;
import dev.purifiedundead.blightedarmaments.BreathgoldContent;
import dev.purifiedundead.blightedarmaments.BreathgoldSettings;
import dev.purifiedundead.blightedarmaments.PlacedGoldData;
import dev.purifiedundead.blightedrain.BlightedRainData;
import dev.purifiedundead.blightedrain.BlightedRainModel;
import dev.purifiedundead.blightedrain.ForestRainFixture;
import dev.purifiedundead.blightedrain.RainEffects;
import dev.purifiedundead.blightedrain.RainExposure;
import dev.purifiedundead.respiteupdate.forest.ForestConfig;
import dev.purifiedundead.respiteupdate.forest.ForestRain;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.util.FakePlayer;

import java.util.UUID;

/** Runs synchronously, in a development forest. No weather commands or tick skips. */
public final class ForestRainChecks {
    private static final String COMMAND = "purifiedundead rain forest ";

    private ForestRainChecks() {}

    private static void check(boolean condition, String detail) {
        if (!condition) throw new AssertionError("Forest rain: " + detail);
    }

    // Raising a roof or the waterline must not change which biome we are testing.
    private static BlockPos column(ServerLevel level, BlockPos root) {
        for (int radius = 0; radius <= 15; radius++)
            for (int x = -radius; x <= radius; x++)
                for (int z = -radius; z <= radius; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) != radius) continue;
                    BlockPos loc = root.offset(x, 0, z);
                    if (!level.hasChunkAt(loc)) continue;
                    BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, loc);
                    if (!ForestRain.isForest(level, surface)) continue;
                    int dy = 1;
                    for (; dy <= 6; dy++) {
                        BlockPos at = surface.above(dy);
                        if (!level.getBlockState(at).is(Blocks.AIR)
                                || !ForestRain.isForest(level, at)) break;
                    }
                    if (dy > 6) return surface.above();
                }
        throw new AssertionError("No stable surface rain column near " + root);
    }

    public static void run(ServerLevel level, BlockPos root) {
        BlockPos pos = column(level, root);
        try (var trial = new ForestRainFixture(level)) {
            commands(level, pos, trial);
            check(
                    PurifiedUndeadScripts.isBlightedForest(level, pos)
                            && PurifiedUndeadScripts.forestRainAt(level, pos)
                            && PurifiedUndeadScripts.blightedRainAt(level, pos)
                            && PurifiedUndeadScripts.exposedToBlightedRain(level, pos)
                            && !PurifiedUndeadScripts.rainActive(level)
                            && !level.isRaining(),
                    "clear sky local rain leaves world weather and event untouched");
            var data = BlightedRainData.get(level);
            data.setBeacon(pos, true);
            check(
                    data.suppressed() && RainExposure.blightedAt(level, pos),
                    "beacon affects global only");
            data.setBeacon(pos, false);
            shelter(level, pos);
            ore(level, pos);
            var cow = EntityType.COW.create(level);
            check(cow != null, "cow fixture");
            cow.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
            cow.tickCount = 1;
            RainEffects.tick(cow);
            String progress = "purified_undead:rain_conversion";
            check(cow.getPersistentData().getInt(progress) == 1, "local conversion");
            trial.activateEvent();
            cow.tickCount = BlightedRainModel.DAMAGE_INTERVAL;
            float health = cow.getHealth();
            RainEffects.tick(cow);
            check(
                    PurifiedUndeadScripts.rainActive(level)
                            && cow.getPersistentData().getInt(progress) == 2
                            && cow.getHealth() == health - 1,
                    "overlap counts one conversion tick and one damage point");
            check(
                    ForestRain.setEnabled(level, false)
                            && !PurifiedUndeadScripts.forestRainAt(level, pos)
                            && PurifiedUndeadScripts.exposedToBlightedRain(level, pos)
                            && PurifiedUndeadScripts.rainActive(level),
                    "independent global rain while local source disabled");
            cow.discard();
        } catch (CommandSyntaxException e) {
            throw new AssertionError("Forest rain command", e);
        } finally {
            for (int i : new int[] {0, 1, 3})
                level.setBlock(pos.above(i), Blocks.AIR.defaultBlockState(), 2);
        }
        System.out.println("FOREST_RAIN_CHECKS_PASS");
    }

    private static void commands(ServerLevel level, BlockPos pos, ForestRainFixture trial)
            throws CommandSyntaxException {
        var server = level.getServer();
        var source = server.createCommandSourceStack().withLevel(level).withPermission(2);
        var dispatcher = server.getCommands().getDispatcher();
        check(
                ForestRain.enabled(level) == ForestConfig.rainDefault(),
                "legacy save config default");
        check(dispatcher.execute(COMMAND + "on", source) == 1 && ForestRain.enabled(level), "on");
        try {
            dispatcher.execute(COMMAND + "off", source.withPermission(0));
            throw new AssertionError("Permission check bypassed");
        } catch (CommandSyntaxException expected) {
            check(ForestRain.enabled(level), "permission denial leaves switch alone");
        }
        var nether = server.getLevel(Level.NETHER);
        if (nether != null) {
            check(
                    !ForestRain.localRain(nether, pos) && !ForestRain.setEnabled(nether, false),
                    "dimension");
            try {
                dispatcher.execute(COMMAND + "off", source.withLevel(nether));
                throw new AssertionError("Dimension check bypassed");
            } catch (CommandSyntaxException expected) {
                check(ForestRain.enabled(level), "wrong dimension leaves switch alone");
            }
        }
        check(
                dispatcher.execute(COMMAND + "off", source) == 1
                        && dispatcher.execute(COMMAND + "status", source) == 1
                        && trial.reload().contains("forestRainOverride")
                        && !PurifiedUndeadScripts.forestRainEnabled(level)
                        && !RainExposure.blightedAt(level, pos),
                "saved off");
        check(
                PurifiedUndeadScripts.setForestRainEnabled(level, true)
                        && trial.reload().getBoolean("forestRainOverride")
                        && ForestRain.enabled(level),
                "script saves on");
        check(
                dispatcher.execute(COMMAND + "reset", source) == 1
                        && !trial.reload().contains("forestRainOverride")
                        && PurifiedUndeadScripts.resetForestRain(level)
                        && ForestRain.enabled(level) == ForestConfig.rainDefault(),
                "reset follows config");
        ForestRain.setEnabled(level, true);
    }

    private static void shelter(ServerLevel level, BlockPos pos) {
        var under = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "UnderLeaves"));
        var above = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "OverLeaves"));
        var roof = pos.above(3);
        under.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
        above.setPos(pos.getX() + .5, pos.getY() + 4, pos.getZ() + .5);
        under.tickCount = 20;
        above.tickCount = 20;
        level.setBlock(roof, Blocks.OAK_LEAVES.defaultBlockState(), 2);
        RainEffects.tick(under);
        RainEffects.tick(above);
        check(
                PurifiedUndeadScripts.blightedRainAt(level, pos)
                        && !PurifiedUndeadScripts.exposedToBlightedRain(level, pos)
                        && !under.hasEffect(MobEffects.DIG_SPEED)
                        && above.hasEffect(MobEffects.DIG_SPEED)
                        && above.hasEffect(MobEffects.DAMAGE_BOOST),
                "two players separated by leaves");
        level.setBlock(roof, Blocks.STONE.defaultBlockState(), 2);
        check(!RainExposure.blighted(under), "solid roof");
        level.setBlock(roof, Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
        check(!RainExposure.blightedAt(level, pos) && RainExposure.blighted(under), "wading head");
        level.setBlock(pos.above(), Blocks.WATER.defaultBlockState(), 2);
        check(!RainExposure.blighted(under), "submerged head");
        level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        under.discard();
        above.discard();
    }

    private static void ore(ServerLevel level, BlockPos pos) {
        var ores = new PlacedGoldData();
        level.setBlock(pos, Blocks.GOLD_ORE.defaultBlockState(), 2);
        ores.placed(pos);
        for (int tick = 1; tick < BreathgoldSettings.CONVERSION_TICKS; tick++) ores.tick(level);
        check(level.getBlockState(pos).is(Blocks.GOLD_ORE), "gold respects configured delay");
        ores.tick(level);
        check(
                level.getBlockState(pos).is(BreathgoldContent.ORE.get()),
                "local rain transforms placed gold");
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
    }
}
