package dev.purifiedundead.config;

import dev.purifiedundead.slate.SlateConfig;
import io.netty.buffer.ByteBuf;
import java.math.BigDecimal;
import java.math.MathContext;
import java.util.function.DoubleSupplier;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import static dev.purifiedundead.config.AccessoryTooltips.Stat.*;
import static dev.purifiedundead.config.PurifiedUndeadConfig.VALUES;
import static dev.purifiedundead.config.PurifiedUndeadConfig.get;

/** Display-only snapshot. No packet ever mutates a config or a server-side gameplay calculation. */
public final class AccessoryTooltips {
    // Fixed wire order in protocol 19. Only these scalar fields are sent, never paths or arbitrary text.
    enum Stat {
        RELICS_ENABLED(() -> get(VALUES.whiteWitchRelicsEnabled) ? 1 : 0),
        SCALE(() -> get(VALUES.whiteWitchRelicEffectScale)),
        COOLDOWN_SCALE(() -> get(VALUES.whiteWitchRelicCooldownScale)),
        FINGER(() -> get(VALUES.relicFingerDamage)),
        CLAW(() -> get(VALUES.relicClawDamage)),
        RIBBON(() -> get(VALUES.relicRibbonExperience)),
        NECKLACE(() -> get(VALUES.relicNecklaceHealing)),
        ROSARY(() -> get(VALUES.relicRosaryHealth)),
        BADGE(() -> get(VALUES.relicBadgeHealth)),
        HEART(dev.purifiedundead.content.relic.RelicRules::tiredHeartDamageBonus),
        STATUE(() -> get(VALUES.statueCooldown)),
        EARRINGS(() -> get(VALUES.earringsCooldown)),
        SHINING(() -> get(VALUES.shiningGuardianHealthBonus)),
        CRIT(() -> get(VALUES.lilyCriticalPerType)),
        LUCK(() -> get(VALUES.lilyLuckPerType)),
        TALISMAN(() -> get(VALUES.talismanMaxLevel)),
        SPIRITS(() -> get(VALUES.spiritsPerTalismanLevel)),
        DROWNED(() -> get(VALUES.eleineDrownedKillsRequired)),
        WARRIOR_SLOTS(() -> get(VALUES.warriorSlots)),
        RELIC_SLOTS(() -> get(VALUES.whiteWitchRelicSlots)),
        FERIN_MELEE(() -> get(VALUES.ferinReversedMeleeMultiplier)),
        FERIN_DRAIN(() -> get(VALUES.ferinLifestealRatio)),
        GROTH_INCOMING(() -> get(VALUES.grothGroundDamageMultiplier)),
        GROTH_CRIT(() -> get(VALUES.grothCriticalDamageBonus)),
        GROTH_STUN(() -> get(VALUES.grothStunDurationTicks)),
        JULIUS_REACH(() -> get(VALUES.juliusReachBonus)),
        JULIUS_SPRINT(() -> get(VALUES.juliusSprintBonusMultiplier)),
        GUARDIANS_ARMOR(() -> get(VALUES.guardianArmorFlatChange)),
        GUARDIANS_SCALE(() -> get(VALUES.guardianArmorScale)),
        ULV_SPEED(() -> get(VALUES.ulvAttackSpeedBonusMultiplier)),
        ULV_LAYER(() -> get(VALUES.ulvBonusPerLayer)),
        ULV_MAX(() -> get(VALUES.ulvMaxLayers)),
        ULV_WINDOW(() -> get(VALUES.ulvComboWindowTicks)),
        ULV_FOLLOW_UP(() -> get(VALUES.ulvFollowUpDamageRatio)),
        ELEINE_MAGIC(() -> get(VALUES.eleineMagicMultiplier)),
        ELEINE_ORB(() -> get(VALUES.eleineOrbChance)),
        ELEINE_DAMAGE(() -> get(VALUES.eleineOrbDamageRatio)),
        HOENIR_HEAL(() -> get(VALUES.hoenirRegenerationRatio)),
        HOENIR_DURATION(() -> get(VALUES.hoenirHarmfulDurationMultiplier)),
        HOENIR_MARK(() -> get(VALUES.hoenirFerinMarkMultiplier)),
        FADEN_LOOT(() -> get(VALUES.fadenFortuneLootingBonus)),
        FADEN_POISON(() -> get(VALUES.fadenPoisonChance)),
        FADEN_AMPLIFIER(() -> get(VALUES.fadenPoisonAmplifier)),
        FADEN_DURATION(() -> get(VALUES.fadenPoisonDurationTicks)),
        MEM_FERIN(() -> get(SlateConfig.ferinBonus)),
        MEM_GROTH(() -> get(SlateConfig.grothDamage)),
        MEM_SISTERS(() -> get(SlateConfig.sistersTicks)),
        MEM_COOLDOWN(() -> get(SlateConfig.sistersCooldown)),
        MEM_SPRINT(() -> get(SlateConfig.sprintDamage)),
        MEM_STEP(() -> get(SlateConfig.speedStepDamage)),
        MEM_SWIM(() -> get(SlateConfig.swimBonus)),
        MEM_ORB(() -> get(SlateConfig.orbChance)),
        MEM_DAMAGE(() -> get(SlateConfig.orbDamage)),
        MEM_CHANCE(() -> get(SlateConfig.statusChance)),
        MEM_DURATION(() -> get(SlateConfig.statusTicks));

        final DoubleSupplier local;

        Stat(DoubleSupplier local) {
            this.local = local;
        }
    }

    private static final Stat[] FIELDS = Stat.values();
    private static final AccessoryTooltips LOCAL = new AccessoryTooltips(null);
    private static volatile AccessoryTooltips display = LOCAL;
    private final double[] values;

    private AccessoryTooltips(double[] values) {
        this.values = values;
    }

    public static AccessoryTooltips capture() {
        double[] values = new double[FIELDS.length];
        for (Stat field : FIELDS) values[field.ordinal()] = field.local.getAsDouble();
        return new AccessoryTooltips(values);
    }

    public void write(ByteBuf out) {
        for (double value : values) out.writeDouble(value);
    }

    public static AccessoryTooltips read(ByteBuf in) {
        if (in.readableBytes() != FIELDS.length * Double.BYTES)
            throw new IllegalArgumentException("Invalid accessory tooltip data length");
        double[] values = new double[FIELDS.length];
        for (Stat field : FIELDS) {
            double value = in.readDouble();
            // Curios uses slot counts for layout. Never accept a larger allocation than the config allows.
            boolean invalid = switch (field) {
                case WARRIOR_SLOTS -> value > 64 || value != Math.rint(value);
                case RELIC_SLOTS -> value > 16 || value != Math.rint(value);
                case GROTH_CRIT -> value > 20;
                case RELICS_ENABLED -> value != 0 && value != 1;
                default -> value > 720000;
            };
            if (!Double.isFinite(value) || value < 0 || invalid)
                throw new IllegalArgumentException("Invalid accessory tooltip number for " + field);
            values[field.ordinal()] = value;
        }
        return new AccessoryTooltips(values);
    }

    public void install() {
        display = this;
    }

    static AccessoryTooltips serverSnapshot() {
        return display == LOCAL ? null : display;
    }

    public static void disconnect() {
        display = LOCAL;
    }

    private double value(Stat field) {
        return values == null ? field.local.getAsDouble() : values[field.ordinal()];
    }

    public static int talismanCap() {
        return (int) display.value(TALISMAN);
    }

    // Curios also renders its own attribute lines from these three values, on both logical sides.
    public static int warriorSlots(boolean client) {
        return (int) (client ? display : LOCAL).value(WARRIOR_SLOTS);
    }

    public static int relicSlots(boolean client) {
        return (int) (client ? display : LOCAL).value(RELIC_SLOTS);
    }

    public static double criticalDamage(boolean client) {
        return (client ? display : LOCAL).value(GROTH_CRIT);
    }

    public static MutableComponent relic(String key) {
        if (display.value(RELICS_ENABLED) == 0)
            return Component.translatable("tooltip.purified_undead.relic_disabled");
        return description(key);
    }

    public static MutableComponent description(String key) {
        return Component.translatable("item.purified_undead." + key, display.arguments(key));
    }

    // Inputs are per piece. The wearer-dependent total in the diary still comes from live attributes.
    Object[] arguments(String key) {
        return switch (key) {
            case "bloodstained_ribbon.summary" -> args(scaled(RIBBON));
            case "ancient_dragon_claw.summary" -> args(scaled(CLAW));
            case "weathered_warrior_necklace.summary" ->
                    args(percent(Math.min(1, value(NECKLACE) * value(SCALE))));
            case "soiled_silver_rosary.summary" -> args(scaled(ROSARY));
            case "kings_shield_badge.summary" -> args(scaled(BADGE));
            case "blighted_finger.summary" -> args(scaled(FINGER));
            case "tired_heart.summary" -> args(scaled(HEART));
            case "shining_guardian_treasure.desc" -> args(scaled(SHINING));
            case "white_priestess_statue.summary" -> args(cooldown(STATUE));
            case "white_priestess_earrings.summary" -> args(cooldown(EARRINGS));
            case "lily_diary.desc" -> args(percent(CRIT), number(value(LUCK)));
            case "ungifted_painting.summary" -> args((int) value(DROWNED));
            case "blighted_spirit.use" -> args((int) value(SPIRITS), (int) value(SPIRITS));
            case "ferin_warrior.effects" -> args(change(FERIN_MELEE), percent(FERIN_DRAIN));
            case "groth_warrior.effects" ->
                    args(change(GROTH_INCOMING), percent(GROTH_CRIT), seconds(GROTH_STUN));
            case "julius_warrior.effects" -> args(number(value(JULIUS_REACH)), change(JULIUS_SPRINT));
            case "guardian_warriors.effects" ->
                    args(number(value(GUARDIANS_ARMOR)), percent(GUARDIANS_SCALE));
            case "ulv_warrior.effects" ->
                    args(change(ULV_SPEED), percent(ULV_LAYER), (int) value(ULV_MAX),
                            seconds(ULV_WINDOW), percent(ULV_FOLLOW_UP));
            case "eleine_warrior.effects" ->
                    args(change(ELEINE_MAGIC), percent(ELEINE_ORB), percent(ELEINE_DAMAGE));
            case "hoenir_warrior.effects" ->
                    args(percent(HOENIR_HEAL), percent(HOENIR_DURATION), change(HOENIR_MARK));
            case "faden_warrior.effects" ->
                    args((int) value(FADEN_LOOT), percent(FADEN_POISON),
                            1 + (int) value(FADEN_AMPLIFIER), seconds(FADEN_DURATION));
            case "blighted_memory_ferin.desc" -> args(percent(MEM_FERIN));
            case "blighted_memory_groth.desc" -> args(percent(MEM_GROTH));
            case "blighted_memory_guardians.desc" -> args(seconds(MEM_SISTERS), seconds(MEM_COOLDOWN));
            case "blighted_memory_julius.desc" -> args(percent(MEM_SPRINT), percent(MEM_STEP));
            case "blighted_memory_eleine.desc" ->
                    args(percent(MEM_SWIM), percent(MEM_ORB), percent(MEM_DAMAGE));
            case "blighted_memory_hoenir.desc" -> args(percent(MEM_CHANCE), seconds(MEM_DURATION));
            default -> args();
        };
    }

    private static Object[] args(Object... values) {
        return values;
    }

    private String scaled(Stat field) {
        return percent(value(field) * value(SCALE));
    }

    private String cooldown(Stat field) {
        long ticks = Math.max(1L, Math.round(value(field) * value(COOLDOWN_SCALE)));
        return number(ticks / 20.0);
    }

    private String seconds(Stat field) {
        return number(value(field) / 20.0);
    }

    private String change(Stat multiplier) {
        double delta = value(multiplier) - 1;
        return (delta > 0 ? "+" : "") + percent(delta);
    }

    private String percent(Stat field) {
        return percent(value(field));
    }

    private static String percent(double fraction) {
        return number(100 * fraction);
    }

    private static String number(double value) {
        if (!Double.isFinite(value)) return "0";
        return BigDecimal.valueOf(value).round(MathContext.DECIMAL64)
                .setScale(6, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}
