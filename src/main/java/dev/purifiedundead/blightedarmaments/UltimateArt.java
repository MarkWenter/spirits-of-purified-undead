package dev.purifiedundead.blightedarmaments;

import java.util.Locale;

public enum UltimateArt {
    THORN_CLEAVE(1.5F, 120),
    LIONS_BLOOD_ROAR(.45F, 300),
    BLASPHEMOUS_LANCE(.60F, 300),
    CLEANSING_NEEDLE_RAIN(.20F, 300),
    BLIGHTED_HOWL(1.2F, 400),
    BLIGHTED_ORBS(.40F, 300),
    WOLF_SLAM(.30F, 160),
    WRAITH_TALONS(8F, 3600);

    public static final int BASE_LEVEL = 5;
    public static final int MAX_SCROLL_LEVEL = 10;
    // The book supports up to 100 bonus levels. Bound pathological external ranks before
    // they reach spatial queries or determine how long a cast entity lives.
    private static final int MAX_CAST_LEVEL = MAX_SCROLL_LEVEL + 100;

    public static int castLevel(int level) {
        return Math.max(BASE_LEVEL, Math.min(MAX_CAST_LEVEL, level));
    }

    public static float levelMultiplier(int level) {
        return (float) Math.pow(1.1, castLevel(level));
    }

    public float damageAt(int level) {
        int rank = castLevel(level);
        float coefficient = damage;
        if (this == BLIGHTED_ORBS) coefficient += .05F * (rank - BASE_LEVEL);
        return coefficient * levelMultiplier(rank);
    }

    public int cooldownAt(int level) {
        int reduction =
                switch (this) {
                    case THORN_CLEAVE -> 10;
                    case WRAITH_TALONS -> 60;
                    default -> 0;
                };
        return Math.max(1, cooldown - reduction * (castLevel(level) - BASE_LEVEL));
    }

    public static float roarRadius(int level) {
        return 8 + (castLevel(level) - BASE_LEVEL) / 2;
    }

    public final String id;
    public final float damage;
    public final int cooldown;

    UltimateArt(float damage, int cooldown) {
        this.id = name().toLowerCase(Locale.ROOT);
        this.damage = UltimateContent.CONFIG.decimal(id + ".damage", damage, 0, 1024);
        this.cooldown = UltimateContent.CONFIG.integer(id + ".cooldownTicks", cooldown, 1, 72000);
    }

    public static UltimateArt byId(String id) {
        for (var art : values()) if (art.id.equals(id)) return art;
        return null;
    }
}
