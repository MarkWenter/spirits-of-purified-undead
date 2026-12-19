package dev.purifiedundead.blightedarmaments;

import java.util.Locale;

public enum UltimateArt {
    // Damage coefficient, current cooldown ticks, pre-diary default for legacy configs.
    THORN_CLEAVE(1.5F, 60, 120, 10),
    LIONS_BLOOD_ROAR(.45F, 80, 300),
    BLASPHEMOUS_LANCE(.60F, 140, 300),
    CLEANSING_NEEDLE_RAIN(.20F, 120, 300),
    BLIGHTED_HOWL(1.2F, 120, 400),
    BLIGHTED_ORBS(.40F, 60, 300),
    WOLF_SLAM(.30F, 80, 160),
    WRAITH_TALONS(8F, 3600, 3600);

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
        return Math.max(minimumCooldown, cooldown - reduction * (castLevel(level) - BASE_LEVEL));
    }

    public static float roarRadius(int level) {
        return 8 + (castLevel(level) - BASE_LEVEL) / 2;
    }

    public final String id;
    public final float damage;
    public final int cooldown;

    private final int minimumCooldown;

    UltimateArt(float damage, int cooldown, int oldDefault) {
        this(damage, cooldown, oldDefault, 1);
    }

    UltimateArt(float damage, int cooldown, int oldDefault, int minimumCooldown) {
        this.minimumCooldown = minimumCooldown;
        this.id = name().toLowerCase(Locale.ROOT);
        this.damage = UltimateContent.CONFIG.decimal(id + ".damage", damage, 0, 1024);
        int configured = UltimateContent.CONFIG.integer(id + ".cooldownTicks", cooldown, 1, 72000);
        // Old installations keep the file they first received. Do not rewrite custom settings.
        if (configured == oldDefault && UltimateContent.LEGACY_COOLDOWNS) configured = cooldown;
        this.cooldown = Math.max(minimumCooldown, configured);
    }

    public static UltimateArt byId(String id) {
        for (var art : values()) if (art.id.equals(id)) return art;
        return null;
    }
}
