package dev.purifiedundead.blightedarmaments;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/** One cue per successful use on the server, including a distinct return call. */
public final class SpiritSounds {
    private SpiritSounds() {}

    static void cast(Player player, SpiritItem.Kind kind, boolean returning) {
        switch (kind) {
            case CHIEF -> play(player, SoundEvents.RAVAGER_ROAR, .72F, .77F);
            case ORPHAN -> play(player, SoundEvents.ENDER_DRAGON_GROWL, .48F, 1.28F);
            case FLAIL, LEADER -> {
                play(player, SoundEvents.CHAIN_PLACE, .85F, .82F);
                play(player, SoundEvents.PLAYER_ATTACK_SWEEP, .48F, .83F);
            }
            case RAVEN -> play(player, SoundEvents.BELL_BLOCK, .48F, returning ? .73F : 1.25F);
            case HOUND -> {
                if (player.isShiftKeyDown()) play(player, SoundEvents.WOLF_WHINE, .45F, .90F);
                else play(player, SoundEvents.WOLF_AMBIENT, .58F, returning ? 1.16F : .76F);
            }
            case FLOWER -> play(player, SoundEvents.AZALEA_LEAVES_BREAK, .8F, .65F);
            case GARDEN -> play(player, SoundEvents.AMETHYST_BLOCK_CHIME, .85F, .6F);
            case CLOUD -> play(player, SoundEvents.BREWING_STAND_BREW, .76F, .72F);
            case SHELL -> play(player, SoundEvents.FIREWORK_ROCKET_LAUNCH, .68F, .66F);
        }
    }

    static void draw(Player player) {
        play(player, SoundEvents.CROSSBOW_LOADING_START, .43F, 1.15F);
    }

    public static void wave(Player player) {
        play(player, SoundEvents.PHANTOM_FLAP, .38F, 1.42F);
    }

    public static void guard(Player player) {
        play(player, SoundEvents.IRON_TRAPDOOR_CLOSE, .44F, .82F);
    }

    static void play(Player player, SoundEvent sound, float volume, float pitch) {
        player.level()
                .playSound(
                        null,
                        player.getX(),
                        player.getY(),
                        player.getZ(),
                        sound,
                        SoundSource.PLAYERS,
                        volume,
                        pitch);
    }
}
