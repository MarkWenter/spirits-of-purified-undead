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
