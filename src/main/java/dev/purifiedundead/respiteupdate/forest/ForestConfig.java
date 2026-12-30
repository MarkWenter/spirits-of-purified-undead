package dev.purifiedundead.respiteupdate.forest;

import net.minecraftforge.common.ForgeConfigSpec;

/** Worldgen reads the installed settings. No per-world registry data is stored here. */
public final class ForestConfig {
    public static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.BooleanValue ENABLED, RAIN, SHADER, SPAWNS;
    private static final ForgeConfigSpec.IntValue COVERAGE, WATER, TREES, UNDERSTORY, LANTERN;

    static {
        var b = new ForgeConfigSpec.Builder();
        b.push("worldgen");
        ENABLED =
                b.comment(
                                "Install forest regions on opening the Overworld. Only new terrain"
                                    + " changes.")
                        .define("enabled", true);
        COVERAGE =
                b.comment(
                                "Target fraction of eligible climates in basis points. Not total"
                                    + " map coverage. Restart required.")
                        .defineInRange("coverage", 800, 0, 10000);
        WATER =
                b.comment(
                                "Nominal percentage of shallow pools on sheltered ground. Steep"
                                    + " slopes stay dry.")
                        .defineInRange("shallowWaterPercent", 27, 0, 65);
        TREES =
                b.comment("Tree attempts per chunk, before the clearing and terrain checks.")
                        .defineInRange("treeAttempts", 6, 0, 20);
        UNDERSTORY =
                b.comment("Attempts per chunk for grass, tall grass and mushrooms.")
                        .defineInRange("plantAttempts", 45, 0, 128);
        LANTERN =
                b.comment(
                                "One hanging light per N blighted trees on average, including"
                                    + " saplings. Zero disables.")
                        .defineInRange("lanternOneIn", 64, 0, 4096);
        b.pop();
        SPAWNS =
                b.comment(
                                "Enable forest variant spawn lists. Off does not reintroduce"
                                    + " vanilla spawns. Restart required.")
                        .define("variantSpawns", true);
        RAIN =
                b.comment("Local blighted rain unless overridden with /purifiedundead rain forest.")
                        .define("rainDefault", true);
        SHADER =
                b.comment(
                                "Use shader-compatible precipitation rendering when supported."
                                    + " Client preference.")
                        .define("shaderRain", true);
        SPEC = b.build();
    }

    private ForestConfig() {}

    public static boolean enabled() {
        return ENABLED.get();
    }

    public static int coverage() {
        return COVERAGE.get();
    }

    public static int water() {
        return WATER.get();
    }

    public static int trees() {
        return TREES.get();
    }

    public static int plants() {
        return UNDERSTORY.get();
    }

    public static int lantern() {
        return LANTERN.get();
    }

    public static boolean spawns() {
        return SPAWNS.get();
    }

    public static boolean rainDefault() {
        return RAIN.get();
    }

    public static boolean shaderRain() {
        return SHADER.get();
    }
}
