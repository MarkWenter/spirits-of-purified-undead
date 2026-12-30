package dev.purifiedundead.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;

import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(
        modid = "purified_undead",
        bus = net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus.MOD,
        value = net.minecraftforge.api.distmarker.Dist.CLIENT)
public final class BlightedRainShaders {
    private static ShaderInstance precipitation;

    private BlightedRainShaders() {}

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void register(net.minecraftforge.client.event.RegisterShadersEvent event) {
        precipitation = null;
        ShaderInstance candidate = null;
        try {
            candidate =
                    new ShaderInstance(
                            event.getResourceProvider(),
                            ResourceLocation.fromNamespaceAndPath(
                                    "purified_undead", "blighted_precipitation"),
                            DefaultVertexFormat.PARTICLE);
            event.registerShader(candidate, value -> precipitation = value);
        } catch (java.io.IOException | RuntimeException | LinkageError failure) {
            if (candidate != null) {
                ShaderInstance rejected = candidate;
                dev.purifiedundead.util.FailureIsolation.run(
                        "weather shader cleanup", rejected::close);
            }
            dev.purifiedundead.util.FailureIsolation.report(
                    "weather shader; using vanilla weather", failure);
        }
    }

    /** Keep the shader pack's weather pass and use rain vertex colours when it is active. */
    public static boolean packActive() {
        return ShaderPackBridge.ACTIVE.enabled();
    }

    public static boolean useVertexTint() {
        return dev.purifiedundead.respiteupdate.forest.ForestConfig.shaderRain() && packActive();
    }

    static boolean shadowPass() {
        return ShaderPackBridge.SHADOW.enabled();
    }

    // Bind only the public, optional Iris API once. Re-evaluate on each pass because
    // a player can switch shader packs in an already running world.
    private static final class ShaderPackBridge {
        static final ShaderPackBridge ACTIVE = new ShaderPackBridge("isShaderPackInUse");
        static final ShaderPackBridge SHADOW = new ShaderPackBridge("isRenderingShadowPass");
        private java.lang.invoke.MethodHandle test;

        private ShaderPackBridge(String method) {
            for (String name :
                    new String[] {
                        "net.irisshaders.iris.api.v0.IrisApi", "net.coderbot.iris.api.v0.IrisApi"
                    }) {
                try {
                    Class<?> api = Class.forName(name);
                    Object instance = api.getMethod("getInstance").invoke(null);
                    test =
                            java.lang.invoke.MethodHandles.publicLookup()
                                    .unreflect(api.getMethod(method))
                                    .bindTo(instance);
                    return;
                } catch (ClassNotFoundException | NoSuchMethodException absent) {
                    // Iris is optional and older versions expose only a subset of the API.
                } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
                    dev.purifiedundead.util.FailureIsolation.report("weather shader API", ex);
                }
            }
        }

        boolean enabled() {
            if (test == null) return false;
            try {
                return (boolean) test.invokeExact();
            } catch (Throwable ex) {
                if (ex instanceof VirtualMachineError fatal) throw fatal;
                if (ex instanceof ThreadDeath fatal) throw fatal;
                test = null;
                dev.purifiedundead.util.FailureIsolation.report("weather shader probe", ex);
                return false;
            }
        }
    }

    public static java.util.function.Supplier<ShaderInstance> weather(
            java.util.function.Supplier<ShaderInstance> vanilla) {
        float intensity = BlightedRainClient.globalIntensity();
        if (intensity <= 0 || precipitation == null || useVertexTint()) return vanilla;
        ShaderInstance shader = precipitation;
        try {
            shader.safeGetUniform("BlightBlend").set(intensity);
            return () -> shader;
        } catch (RuntimeException | LinkageError failure) {
            precipitation = null;
            dev.purifiedundead.util.FailureIsolation.report(
                    "weather shader uniform; using vanilla weather", failure);
            return vanilla;
        }
    }
}
