package dev.purifiedundead.progress;

import dev.purifiedundead.content.ModItems;
import dev.purifiedundead.config.PurifiedUndeadConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** The painting uses the existing Eleine progress, including pre-update kills and pending rewards. */
public final class EleineAcquisitionEvents {
    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (!PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.eleineAcquisitionEnabled)
                || !(event.getEntity() instanceof Drowned
                        || event.getEntity().getType()
                                == dev.purifiedundead.blightedrain.mob.BlightedMobContent.WITCH
                                        .get())
                || !(event.getSource().getEntity() instanceof ServerPlayer player)
                || !player.getOffhandItem().is(ModItems.UNGIFTED_PAINTING.get())) {
            return;
        }
        if (WarriorRewardService.recordEleineDrownedKill(player)
                && !player.getAbilities().instabuild) {
            player.getOffhandItem().shrink(1);
        }
    }
}
