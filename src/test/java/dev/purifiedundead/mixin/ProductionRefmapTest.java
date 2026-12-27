package dev.purifiedundead.mixin;

import com.google.gson.*;
import org.junit.jupiter.api.Test;
import java.io.*;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;

/** Production Forge resolves annotations with JVM internal class names, not Java dotted names. */
class ProductionRefmapTest {
    @Test
    void allMixinMappingsUseRuntimeClassKeysInBothContexts() throws Exception {
        try (var input = getClass().getResourceAsStream("/purified_undead.refmap.json")) {
            assertNotNull(input);
            var root =
                    JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8))
                            .getAsJsonObject();
            var mappings = root.getAsJsonObject("mappings");
            assertEquals(mappings, root.getAsJsonObject("data").getAsJsonObject("searge"));
            assertEquals(25, mappings.size());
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
