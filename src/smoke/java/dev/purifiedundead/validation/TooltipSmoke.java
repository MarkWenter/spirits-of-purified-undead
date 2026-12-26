package dev.purifiedundead.validation;

import dev.purifiedundead.config.AccessoryTooltips;
import dev.purifiedundead.config.PurifiedUndeadConfig;
import dev.purifiedundead.config.TooltipFixture;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class TooltipSmoke {
    private TooltipSmoke() {}

    public static void run(Minecraft mc) {
        int goal = PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.eleineDrownedKillsRequired);
        check(mc, "ungifted_painting.summary", goal);
        var original = TooltipFixture.simulateServer();
        try {
            check(mc, "tired_heart.summary", "48");
            check(mc, "white_priestess_statue.summary", "0.05");
            check(mc, "ungifted_painting.summary", 13);
            check(mc, "ferin_warrior.effects", "-12.5", "21.25");
            check(mc, "blighted_memory_ferin.desc", "175");
            check(mc, "lily_diary.desc", "7.8", "1.125");
            AccessoryTooltips.disconnect();
            check(mc, "ungifted_painting.summary", goal);
        } finally {
            original.install();
        }
        check(mc, "ungifted_painting.summary", goal);
        System.out.println("ACCESSORY_TOOLTIPS_OK login, 48%, 0.05s, 13 kills, -12.5%, diary, memory, reset");
    }

    private static void check(Minecraft mc, String key, Object... expected) {
        String id = key.substring(0, key.indexOf('.'));
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath("purified_undead", id)));
        for (var line : stack.getTooltipLines(mc.player, TooltipFlag.NORMAL)) {
            if (line.getContents() instanceof TranslatableContents t
                    && t.getKey().equals("item.purified_undead." + key)) {
                String rendered = line.getString();
                if (!Arrays.equals(t.getArgs(), expected) || rendered.equals(t.getKey())
                        || rendered.contains("%s") || rendered.contains("%%"))
                    throw new IllegalStateException("Bad tooltip " + key + " " + rendered);
                for (Object arg : expected)
                    if (!rendered.contains(arg.toString()))
                        throw new IllegalStateException("Missing argument " + arg + " in " + rendered);
                return;
            }
        }
        throw new IllegalStateException("No item tooltip for " + key);
    }
}
