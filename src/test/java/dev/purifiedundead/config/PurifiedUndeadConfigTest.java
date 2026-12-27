package dev.purifiedundead.config;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PurifiedUndeadConfigTest {
    @Test
    void defaultsPreserveTheConfirmedFirstReleaseRules() {
        assertEquals(8, PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.warriorSlots));
        assertEquals(3, PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.whiteWitchRelicSlots));
        assertEquals(15, PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.talismanMaxLevel));
        assertEquals(
                4, PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.spiritsPerTalismanLevel));
        assertEquals(
                List.of(0.75D, 0.75D, 0.65D, 0.65D, 1.25D),
                PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.ferinStageDamageMultipliers));
        assertEquals(5, PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.ulvMaxLayers));
        assertEquals(
                3,
                PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.eleineDrownedKillsRequired));
        assertEquals(
                3,
                PurifiedUndeadConfig.get(
                        PurifiedUndeadConfig.VALUES.hoenirNegativeEffectsRequired));
    }

    @Test
    void ferinStageListIsValidatedAsOneOrderedGroup() {
        net.minecraftforge.common.ForgeConfigSpec.ValueSpec stages =
                PurifiedUndeadConfig.ACCESSORIES_SPEC.getSpec().get("ferin.stageDamageMultipliers");
        assertTrue(stages.test(List.of(0D, 0.5D, 1D, 1.5D, 20D)));
        for (var invalid : List.of(
                List.of(1D, 2D, 3D, 4D),
                List.of(1D, 2D, 3D, 4D, 5D, 6D),
                List.of(1D, -0.1D, 3D, 4D, 5D),
                List.of(1D, 2D, Double.NaN, 4D, 5D),
                List.of(1D, 2D, 3D, "4", 5D),
                List.of(1D, 2D, 3D, 4D, 20.1D))) {
            org.junit.jupiter.api.Assertions.assertFalse(stages.test(invalid));
            assertEquals(List.of(.75D, .75D, .65D, .65D, 1.25D), stages.correct(invalid));
        }
    }

    @Test
    void purificationEyeDefaultsKeepFullProgressRecipeAndNoDelay() {
        var values = PurifiedUndeadConfig.VALUES;
        assertTrue(PurifiedUndeadConfig.get(values.purificationEyeEnabled));
        assertTrue(PurifiedUndeadConfig.get(values.purificationEyeCraftingEnabled));
        assertEquals(0, PurifiedUndeadConfig.get(values.purificationEyeCooldownTicks));
        assertEquals(625, PurifiedUndeadConfig.purificationEyeRadius());
    }

    @Test
    void futureRelicControlsStartEnabledAndNeutral() {
        assertTrue(PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.whiteWitchRelicsEnabled));
        assertEquals(
                1.0D,
                PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.whiteWitchRelicEffectScale));
        assertEquals(
                1.0D,
                PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.whiteWitchRelicCooldownScale));
    }
}
