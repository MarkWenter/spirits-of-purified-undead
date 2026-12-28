package dev.purifiedundead.church;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;

import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

class WhiteChurchTest {
    private static final Path DATA = Path.of("src/main/resources/data/purified_undead");

    @Test
    void oneVesselAndEveryContainerHasItsTable() throws Exception {
        try (var in = Files.newInputStream(DATA.resolve("structures/white_church_ruins.nbt"))) {
            var template = NbtIo.readCompressed(in);
            var palette = template.getList("palette", Tag.TAG_COMPOUND);
            var blocks = template.getList("blocks", Tag.TAG_COMPOUND);
            int occupied = 0;
            var rewards = new HashMap<String, Integer>();
            for (int i = 0; i < blocks.size(); i++) {
                var block = blocks.getCompound(i);
                var state = palette.getCompound(block.getInt("state"));
                String name = state.getString("Name");
                if (name.equals("purified_undead:vessel_pedestal")) {
                    var pos = block.getList("pos", Tag.TAG_INT);
                    assertArrayEquals(
                            new int[] {53, 4, 32},
                            new int[] {pos.getInt(0), pos.getInt(1), pos.getInt(2)});
                    assertEquals("true", state.getCompound("Properties").getString("occupied"));
                    occupied++;
                }
                if (name.equals("minecraft:barrel") || name.equals("minecraft:chest")) {
                    rewards.merge(block.getCompound("nbt").getString("LootTable"), 1, Integer::sum);
                }
            }
            assertEquals(1, occupied);
            assertEquals(
                    Map.of(
                            "minecraft:chests/stronghold_library",
                            1,
                            "purified_undead:chests/white_church/provisions",
                            34,
                            "purified_undead:chests/white_church/watchkeeper",
                            1),
                    rewards);
        }
    }

    @Test
    void towerAlwaysHasOneChief() throws Exception {
        var table =
                JsonParser.parseString(
                                Files.readString(
                                        DATA.resolve(
                                                "loot_tables/chests/white_church/watchkeeper.json")))
                        .getAsJsonObject();
        var pool = table.getAsJsonArray("pools").get(0).getAsJsonObject();
        assertEquals(1, pool.get("rolls").getAsInt());
        assertFalse(pool.has("conditions"));
        var entries = pool.getAsJsonArray("entries");
        assertEquals(1, entries.size());
        assertEquals(
                "purified_undead:guardian_chief",
                entries.get(0).getAsJsonObject().get("name").getAsString());
    }
}
