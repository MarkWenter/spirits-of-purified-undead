package dev.purifiedundead.config;

import com.google.gson.JsonParser;
import io.netty.buffer.Unpooled;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

import static dev.purifiedundead.config.AccessoryTooltips.Stat.*;
import static org.junit.jupiter.api.Assertions.*;

class AccessoryTooltipsTest {
    @Test
    void bothLanguagesUseTheSameArgumentsAndEscapeLiteralPercentSigns() throws Exception {
        var snapshot = AccessoryTooltips.capture();
        var keys = List.of(
                "ferin_warrior.effects",
                "groth_warrior.effects",
                "julius_warrior.effects",
                "guardian_warriors.effects",
                "ulv_warrior.effects",
                "eleine_warrior.effects",
                "hoenir_warrior.effects",
                "faden_warrior.effects",
                "bloodstained_ribbon.summary",
                "ancient_dragon_claw.summary",
                "weathered_warrior_necklace.summary",
                "soiled_silver_rosary.summary",
                "white_priestess_statue.summary",
                "blighted_finger.summary",
                "kings_shield_badge.summary",
                "white_priestess_earrings.summary",
                "lily_diary.desc",
                "blighted_memory_groth.desc",
                "blighted_memory_guardians.desc",
                "blighted_memory_julius.desc",
                "blighted_memory_eleine.desc",
                "blighted_memory_hoenir.desc",
                "blighted_memory_ferin.desc",
                "shining_guardian_treasure.desc",
                "tired_heart.summary",
                "ungifted_painting.summary",
                "blighted_spirit.use");
        for (String language : List.of("zh_cn", "en_us")) {
            Path path = Path.of("src/main/resources/assets/purified_undead/lang", language + ".json");
            var translations = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            for (String key : keys) {
                String text = translations.get("item.purified_undead." + key).getAsString();
                int count = snapshot.arguments(key).length;
                assertTrue(count > 0, key);
                assertEquals(count, text.split("%s", -1).length - 1, language + " " + key);
                assertFalse(text.replace("%s", "").replace("%%", "").contains("%"), key);
            }
        }
    }

    @Test
    void conversionUsesEffectiveOnePieceBonusesAndGameTickRounding() {
        var buf = Unpooled.buffer();
        try {
            AccessoryTooltips.capture().write(buf);
            buf.setDouble(SCALE.ordinal() * 8, 2.5);
            buf.setDouble(HEART.ordinal() * 8, .125);
            buf.setDouble(NECKLACE.ordinal() * 8, .6);
            buf.setDouble(COOLDOWN_SCALE.ordinal() * 8, .5);
            buf.setDouble(STATUE.ordinal() * 8, 105);
            buf.setDouble(EARRINGS.ordinal() * 8, 1);
            buf.setDouble(GROTH_INCOMING.ordinal() * 8, .825);
            buf.setDouble(GROTH_CRIT.ordinal() * 8, .375);
            buf.setDouble(MEM_COOLDOWN.ordinal() * 8, 37);
            var settings = AccessoryTooltips.read(buf);
            assertArrayEquals(new Object[]{"31.25"}, settings.arguments("tired_heart.summary"));
            assertArrayEquals(new Object[]{"100"}, settings.arguments("weathered_warrior_necklace.summary"));
            assertArrayEquals(new Object[]{"2.65"}, settings.arguments("white_priestess_statue.summary"));
            assertArrayEquals(new Object[]{"0.05"}, settings.arguments("white_priestess_earrings.summary"));
            assertArrayEquals(new Object[]{"-17.5", "37.5", "3"}, settings.arguments("groth_warrior.effects"));
            assertArrayEquals(new Object[]{"50", "1.85"}, settings.arguments("blighted_memory_guardians.desc"));
        } finally {
            buf.release();
        }
    }

    @Test
    void remoteValuesNeverChangeServerGameplayAndAreDroppedOnDisconnect() {
        var buf = Unpooled.buffer();
        try {
            AccessoryTooltips.capture().write(buf);
            buf.setDouble(WARRIOR_SLOTS.ordinal() * 8, 11);
            buf.setDouble(RELIC_SLOTS.ordinal() * 8, 4);
            buf.setDouble(GROTH_CRIT.ordinal() * 8, .725);
            buf.setDouble(TALISMAN.ordinal() * 8, 19);
            AccessoryTooltips.read(buf).install();
            assertEquals(11, AccessoryTooltips.warriorSlots(true));
            assertEquals(4, AccessoryTooltips.relicSlots(true));
            assertEquals(.725, AccessoryTooltips.criticalDamage(true));
            assertEquals(19, AccessoryTooltips.talismanCap());
            assertEquals(8, AccessoryTooltips.warriorSlots(false));
            assertEquals(3, AccessoryTooltips.relicSlots(false));
            assertEquals(.5, AccessoryTooltips.criticalDamage(false));
        } finally {
            AccessoryTooltips.disconnect();
            buf.release();
        }
        assertNull(AccessoryTooltips.serverSnapshot());
        assertEquals(8, AccessoryTooltips.warriorSlots(true));
        assertEquals(15, AccessoryTooltips.talismanCap());
    }

    @Test
    void badDisplayPayloadsCannotReplaceTheCurrentSnapshot() {
        var buf = Unpooled.buffer();
        try {
            AccessoryTooltips.capture().write(buf);
            int size = buf.readableBytes();
            assertThrows(IllegalArgumentException.class, () -> AccessoryTooltips.read(buf.slice(0, size - 1)));
            buf.setDouble(RELIC_SLOTS.ordinal() * 8, 17);
            assertThrows(IllegalArgumentException.class, () -> AccessoryTooltips.read(buf.duplicate()));
            buf.setDouble(RELIC_SLOTS.ordinal() * 8, 3);
            for (double invalid : new double[]{-1, 720001, Double.NaN, Double.POSITIVE_INFINITY}) {
                buf.setDouble(SCALE.ordinal() * 8, invalid);
                assertThrows(IllegalArgumentException.class, () -> AccessoryTooltips.read(buf.duplicate()).install());
                assertNull(AccessoryTooltips.serverSnapshot());
            }
        } finally {
            buf.release();
        }
    }
}
