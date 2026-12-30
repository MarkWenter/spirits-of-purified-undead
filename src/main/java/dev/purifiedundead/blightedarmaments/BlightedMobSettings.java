package dev.purifiedundead.blightedarmaments;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;

/** A single startup snapshot for spawn attributes, conversions and damage. */
public final class BlightedMobSettings {
    public static final String FILE = "purified_undead-blighted-mobs.properties";
    public record Profile(double maxHealth, double conversionFactor, float damageMultiplier) {}

    private final Map<String, Profile> profiles = new HashMap<>();
    private final float slam;
    private final float whip;

    private static final class Loaded {
        private static final BlightedMobSettings INSTANCE =
                new BlightedMobSettings(new ArmamentProperties(FILE));
    }

    BlightedMobSettings(ArmamentProperties config) {
        // Each conversion scales the source's own base and flat health modifiers
        // relative to an unmodified vanilla source. King and golem use fixed HP.
        add(config, "warden", 2000, 500, true);
        add(config, "golem", 200, 100, true);
        add(config, "king", 100, 24, true);
        add(config, "zombie", 30, 20, true);
        add(config, "skeleton", 30, 20, true);
        add(config, "drowned", 30, 20, true);
        add(config, "husk", 30, 20, true);
        add(config, "stray", 30, 20, true);
        add(config, "villager", 30, 20, true);
        add(config, "pillager", 48, 24, true);
        add(config, "vindicator", 48, 24, true);
        add(config, "witch", 52, 26, true);
        add(config, "spider", 24, 16, true);
        // Forest natives have no vanilla conversion source. Use their own base values.
        add(config, "shroom", 12, 12, true);
        add(config, "treant", 40, 40, true);
        add(config, "pig", 20, 10, false);
        add(config, "cow", 20, 10, false);
        add(config, "sheep", 16, 8, false);
        add(config, "chicken", 8, 4, false);
        equine(config, "blighted_horse");
        equine(config, "blighted_donkey");
        slam = config.decimal("blighted_warden.slamMultiplier", 1, 0, 16);
        whip = config.decimal("blighted_warden.whipMultiplier", .4F, 0, 16);
    }

    private void add(ArmamentProperties config, String name, int hp, int vanilla, boolean attacks) {
        String key = "blighted_" + name;
        double health = config.decimal(key + ".maxHealth", hp, 1,
                name.equals("warden") ? 1_000_000 : 1024);
        float damage = attacks ? config.decimal(key + ".damageMultiplier", 1, 0, 16) : 1;
        profiles.put(key, new Profile(health, health / vanilla, damage));
    }

    private void equine(ArmamentProperties config, String key) {
        double multiplier = config.decimal(key + ".healthMultiplier", 2, .1F, 16);
        // AbstractHorse starts with 53 HP before randomizeAttributes rolls the actual base.
        profiles.put(key, new Profile(53 * multiplier, multiplier, 1));
    }

    Profile profile(String key) {
        return profiles.get(key);
    }

    public static Profile of(EntityType<?> type) {
        var key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        return key != null && "purified_undead".equals(key.getNamespace())
                ? Loaded.INSTANCE.profile(key.getPath()) : null;
    }

    public static float wardenStrike(boolean landing) {
        return landing ? Loaded.INSTANCE.slam : Loaded.INSTANCE.whip;
    }
}
