package dev.purifiedundead.combat;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class LilyDamageTest {
    @Test void fixedBaseAndPositiveBonuses() {
        assertEquals(2f, LilyDamage.combine(2, 0, 0, 1));
        assertEquals(4f, LilyDamage.combine(2 + 2, 0, 0, 1));
        assertEquals(11.25f, LilyDamage.combine(2, 3, .5, 1.5));
        assertEquals(2f, LilyDamage.combine(2, Double.NaN, -1, Double.POSITIVE_INFINITY));
    }

    @Test void fractionalPierceDoesNotRoundTheArmorValue() {
        assertEquals(7.7f, LilyDamage.armor(11, .3), 1e-6);
        assertEquals(11f, LilyDamage.armor(11, 0));
        assertEquals(0f, LilyDamage.armor(11, 1));
        assertEquals(11f, LilyDamage.armor(11, Double.NaN));
    }

    @Test void includesOffensiveStatsWithoutDuplicatingCritOrDefenses() {
        for (String name : new String[] {"magic_damage", "fire_damage", "cold_damage",
                "generic.fire_damage", "spell_power", "fire_spell_power", "summon_damage",
                "projectile_damage", "arrow_damage"})
            assertTrue(LilyDamage.offensive(name), name);
        for (String name : new String[] {"crit_damage", "attack_damage", "self_damage",
                "fall_damage", "fire_damage_taken", "incoming_damage", "magic_resistance"})
            assertFalse(LilyDamage.offensive(name), name);
    }
}
