package dev.purifiedundead.mixin;

import com.google.gson.*;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import java.io.*;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;

/** Production Forge resolves annotations with JVM internal class names, not Java dotted names. */
class ProductionRefmapTest {
    // An access transformer can widen any vanilla field before Mixin validates aliases.
    @Test
    void registeredMixinsDoNotAliasShadowFields() throws IOException {
        for (String config : new String[]{"purified_undead.mixins.json", "purified_undead.visual.mixins.json"}) {
            JsonObject json;
            try (var input = getClass().getResourceAsStream("/" + config)) {
                assertNotNull(input, config);
                json = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
            }
            String prefix = "/" + json.get("package").getAsString().replace('.', '/') + "/";
            for (String side : new String[]{"mixins", "client", "server"}) {
                if (!json.has(side)) continue;
                for (var name : json.getAsJsonArray(side)) {
                    String path = prefix + name.getAsString() + ".class";
                    try (var input = getClass().getResourceAsStream(path)) {
                        assertNotNull(input, path);
                        var node = new ClassNode();
                        new ClassReader(input).accept(node, ClassReader.SKIP_CODE);
                        for (var field : node.fields) {
                            if (field.visibleAnnotations == null) continue;
                            for (var annotation : field.visibleAnnotations) {
                                if ("Lorg/spongepowered/asm/mixin/Shadow;".equals(annotation.desc)
                                        && annotation.values != null) {
                                    assertFalse(annotation.values.contains("aliases"), path + " " + field.name);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    void allMixinMappingsUseRuntimeClassKeysInBothContexts() throws Exception {
        try (var input = getClass().getResourceAsStream("/purified_undead.refmap.json")) {
            assertNotNull(input);
            var root =
                    JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8))
                            .getAsJsonObject();
            var mappings = root.getAsJsonObject("mappings");
            assertEquals(mappings, root.getAsJsonObject("data").getAsJsonObject("searge"));
            assertEquals(27, mappings.size());
            assertEquals("f_36954_:Z",
                    mappings.getAsJsonObject("dev/purifiedundead/mixin/PurificationEyeMixin")
                            .get("surviveAfterDeath").getAsString());
            assertEquals("f_254681_:Lnet/minecraft/world/level/biome/BiomeSource;",
                    mappings.getAsJsonObject("dev/purifiedundead/mixin/ChurchRingsMixin")
                            .get("biomeSource").getAsString());
            assertEquals("m_202354_()Z",
                    mappings.getAsJsonObject("dev/purifiedundead/mixin/GuardianAttackInvoker")
                            .get("startAttack").getAsString());
            String spin =
                    "(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFF)V";
            assertEquals(
                    "m_7523_" + spin,
                    mappings.getAsJsonObject("dev/purifiedundead/mixin/FinSurgePoseMixin")
                            .get("setupRotations" + spin)
                            .getAsString());
            String hit = "(Lnet/minecraft/world/damagesource/DamageSource;F)F";
            var lily = mappings.getAsJsonObject("dev/purifiedundead/mixin/LilyArmorMixin");
            assertEquals("m_21161_" + hit, lily.get("getDamageAfterArmorAbsorb" + hit).getAsString());
            String combat = "Lnet/minecraft/world/damagesource/CombatRules;";
            assertEquals(combat + "m_19272_(FFF)F",
                    lily.get(combat + "getDamageAfterAbsorb(FFF)F").getAsString());
            var defense = mappings.getAsJsonObject("dev/purifiedundead/mixin/CorrosionDamageMixin");
            assertEquals(
                    "m_21161_" + hit, defense.get("getDamageAfterArmorAbsorb" + hit).getAsString());
            assertEquals(
                    "m_6515_" + hit, defense.get("getDamageAfterMagicAbsorb" + hit).getAsString());
            String update = "(Lnet/minecraft/world/effect/MobEffectInstance;)Z";
            assertEquals(
                    "m_19558_" + update,
                    mappings.getAsJsonObject("dev/purifiedundead/mixin/CorrosionStackMixin")
                            .get("update" + update)
                            .getAsString());
            var volley = mappings.getAsJsonObject("dev/purifiedundead/mixin/FallenVolleyMixin");
            assertEquals(
                    "m_5790_(Lnet/minecraft/world/phys/EntityHitResult;)V",
                    volley.get("onHitEntity").getAsString());
            String signature = "(Lnet/minecraft/world/damagesource/DamageSource;F)Z";
            assertEquals(
                    "Lnet/minecraft/world/entity/Entity;m_6469_" + signature,
                    volley.get("Lnet/minecraft/world/entity/Entity;hurt" + signature)
                            .getAsString());
            assertEquals(
                    "m_5603_(Lnet/minecraft/world/entity/Entity;)Z",
                    volley.get("canHitEntity").getAsString());
            var ward = mappings.getAsJsonObject("dev/purifiedundead/mixin/LongingMixin");
            String wardSignature =
                    "(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z";
            assertEquals(
                    "m_147207_" + wardSignature,
                    ward.get("addEffect" + wardSignature).getAsString());
            var seal =
                    mappings.getAsJsonObject("dev/purifiedundead/mixin/ImmaculateEffectDataMixin");
            assertEquals(
                    "m_19555_(Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/nbt/CompoundTag;",
                    seal.get("save").getAsString());
            assertEquals(
                    "m_19560_(Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/world/effect/MobEffectInstance;",
                    seal.get("load").getAsString());
            for (String key : mappings.keySet()) {
                assertTrue(key.startsWith("dev/purifiedundead/mixin/"), key);
                assertFalse(key.contains("."), key);
                assertNotNull(getClass().getResource("/" + key + ".class"), key);
            }
            var kill = mappings.getAsJsonObject("dev/purifiedundead/mixin/MemoryKillCriteriaMixin");
            assertEquals(
                    "m_48130_(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/level/storage/loot/LootContext;Lnet/minecraft/world/damagesource/DamageSource;)Z",
                    kill.get(
                                    "matches(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/level/storage/loot/LootContext;Lnet/minecraft/world/damagesource/DamageSource;)Z")
                            .getAsString());
            assertEquals(
                    "f_268479_:Lnet/minecraft/tags/TagKey;",
                    mappings.getAsJsonObject("dev/purifiedundead/mixin/MemoryTagPredicateAccessor")
                            .get("tag")
                            .getAsString());
        }
    }
}
