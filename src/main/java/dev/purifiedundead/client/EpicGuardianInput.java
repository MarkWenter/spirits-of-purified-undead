package dev.purifiedundead.client;

import java.lang.reflect.Method;

/** Ask Epic Fight for a normal attack, respecting its lockouts, rebound keys and skill reservations. */
final class EpicGuardianInput {
    private static boolean disabled;
    private static Method combat, active, instance, attack;
    private static Object key;

    private static void bind() throws ReflectiveOperationException {
        String input = "yesman.epicfight.api.client.input.";
        var manager = Class.forName(input + "InputManager");
        var action = Class.forName(input + "action.InputAction");
        var keys = Class.forName(input + "action.EpicFightInputAction");
        key = keys.getField("ATTACK").get(null);
        active = manager.getMethod("isActionActive", action);
        var engine = Class.forName("yesman.epicfight.client.events.engine.ControlEngine");
        combat = engine.getMethod("shouldDisableVanillaAttack");
        instance = Class.forName("yesman.epicfight.client.ClientEngine").getMethod("getInstance");
        attack = engine.getDeclaredMethod("maybeAttack");
        if (!attack.trySetAccessible()) throw new IllegalAccessException("ControlEngine.maybeAttack");
    }

    static boolean handled() {
        if (disabled) return false;
        try {
            if (combat == null) bind();
            if (!Boolean.TRUE.equals(combat.invoke(null))) return false;
            if (Boolean.TRUE.equals(active.invoke(null, key))) {
                var engine = instance.invoke(null);
                if (engine != null) engine = engine.getClass().getField("controlEngine").get(engine);
                if (engine != null) attack.invoke(engine);
            }
            return true;
        } catch (ReflectiveOperationException | LinkageError | SecurityException ex) {
            disabled = true;
            com.mojang.logging.LogUtils.getLogger().warn("Epic Fight guardian hold hook unavailable", ex);
            return false;
        }
    }

    private EpicGuardianInput() {}
}
