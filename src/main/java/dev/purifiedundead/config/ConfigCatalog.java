package dev.purifiedundead.config;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import dev.purifiedundead.slate.SlateConfig;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/** Read-only catalog of existing keys; does not rewrite files or change client-local settings. */
public final class ConfigCatalog {
    private static final Map<String, ForgeConfigSpec.ConfigValue<?>> COMMON =
            collect(PurifiedUndeadConfig.SPEC);
    private static final Map<String, ForgeConfigSpec.ConfigValue<?>> ACCESSORIES =
            collect(PurifiedUndeadConfig.ACCESSORIES_SPEC);
    private static final Map<String, ForgeConfigSpec.ConfigValue<?>> SLATE = collect(SlateConfig.SPEC);

    private ConfigCatalog() {}

    // Use the registered files, not field visibility or historical migration sections.
    private static Map<String, ForgeConfigSpec.ConfigValue<?>> collect(ForgeConfigSpec spec) {
        var result = new TreeMap<String, ForgeConfigSpec.ConfigValue<?>>();
        collect(spec.getValues(), result);
        return Collections.unmodifiableMap(result);
    }

    private static void collect(
            UnmodifiableConfig section, Map<String, ForgeConfigSpec.ConfigValue<?>> result) {
        for (var entry : section.entrySet()) {
            Object value = entry.getValue();
            if (value instanceof UnmodifiableConfig child) collect(child, result);
            else if (value instanceof ForgeConfigSpec.ConfigValue<?> v)
                result.put(String.join(".", v.getPath()), v);
        }
    }

    public static Map<String, ForgeConfigSpec.ConfigValue<?>> values(String file) {
        return switch (file) {
            case "common" -> COMMON;
            case "accessories" -> ACCESSORIES;
            case "slate" -> SLATE;
            default -> throw new IllegalArgumentException("Use common, accessories or slate");
        };
    }

    public static Object value(String file, String key) {
        var v = values(file).get(key);
        if (v == null) throw new IllegalArgumentException("Unknown config key");
        return PurifiedUndeadConfig.get(v);
    }
}
