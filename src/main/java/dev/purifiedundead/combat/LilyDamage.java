package dev.purifiedundead.combat;

/** Pure arithmetic. Never use the melee damage snapshot as the base of a Lily slash. */
final class LilyDamage {
    private LilyDamage() {}

    static float armor(float armor, double fraction) {
        if (!Double.isFinite(fraction)) return armor;
        return (float) (armor * (1 - Math.min(1, Math.max(0, fraction))));
    }

    static double positive(double value) {
        return value > 0 && Double.isFinite(value) ? value : 0;
    }

    static float combine(double base, double flat, double baseScale, double totalScale) {
        double result = (base + positive(flat)) * (1 + positive(baseScale)) * Math.max(1, totalScale);
        return result < Float.MAX_VALUE && result >= 0 ? (float) result : (float) base;
    }

    /** Only offensive amounts. Never treat resistance, crit damage, incoming damage or
     * self-damage attributes as outgoing bonuses. Typical power stats have neutral value 1. */
    static boolean offensive(String path) {
        if (path.startsWith("generic.")) path = path.substring(8);
        return path.equals("spell_power") || path.endsWith("_spell_power")
                || path.equals("spell_damage") || path.equals("magic_damage")
                || path.equals("magic_power") || path.equals("summon_damage")
                || path.equals("projectile_damage") || path.equals("arrow_damage")
                || path.equals("current_hp_damage") || path.equals("ranged_damage")
                || path.equals("melee_damage") || path.equals("physical_damage")
                || path.equals("elemental_damage") || path.equals("fire_damage")
                || path.equals("frost_damage") || path.equals("ice_damage")
                || path.equals("cold_damage") || path.equals("lightning_damage")
                || path.equals("arcane_damage") || path.equals("holy_damage")
                || path.equals("nature_damage") || path.equals("poison_damage")
                || path.equals("blood_damage") || path.equals("shadow_damage")
                || path.equals("ender_damage") || path.equals("water_damage")
                || path.equals("damage_bonus") || path.equals("damage_multiplier");
    }
}
