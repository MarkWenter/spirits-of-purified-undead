package dev.purifiedundead.purification;

import dev.purifiedundead.api.ProgressChangedEvent;
import dev.purifiedundead.config.PurifiedUndeadConfig;
import dev.purifiedundead.progress.ContractProgressService;
import dev.purifiedundead.progress.WhiteWitchTalisman;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.network.FriendlyByteBuf;
import com.google.gson.JsonObject;

import java.util.List;
import java.util.function.Supplier;

public final class PurificationEyeRecipe extends ShapelessRecipe {
    private static final DeferredRegister<RecipeSerializer<?>> TYPES =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, "purified_undead");
    private static final Supplier<RecipeSerializer<PurificationEyeRecipe>> TYPE =
            TYPES.register("eye_of_purification", EyeSerializer::new);
    private static final ThreadLocal<Player> CRAFTER = new ThreadLocal<>();
    private static final ResourceLocation ID =
            ResourceLocation.fromNamespaceAndPath("purified_undead", "eye_of_purification");

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        var bus = net.minecraftforge.common.MinecraftForge.EVENT_BUS;
        bus.addListener(PurificationEyeRecipe::login);
        bus.addListener(PurificationEyeRecipe::changed);
    }

    private static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) syncBook(player);
    }

    private static void changed(ProgressChangedEvent event) {
        if (event.before().talismanLevel() == event.after().talismanLevel()) return;
        var player = event.player();
        syncBook(player);
        // Also invalidate a result that was on screen during an administrator level change.
        var menu = player.containerMenu;
        if (menu instanceof net.minecraft.world.inventory.CraftingMenu || menu == player.inventoryMenu)
            menu.slotsChanged(player.getInventory());
    }

    private static void syncBook(ServerPlayer player) {
        if (player.connection == null) return;
        player.serverLevel().getServer().getRecipeManager().byKey(ID).ifPresent(recipe -> {
            if (unlocked(player)) player.awardRecipes(List.of(recipe));
            else player.resetRecipes(List.of(recipe));
        });
    }

    public static boolean unlocked(ServerPlayer player) {
        return PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.purificationEyeCraftingEnabled)
                && ContractProgressService.talismanLevel(player) >= WhiteWitchTalisman.maxLevel();
    }

    public static Player swapCrafter(Player next) {
        Player old = CRAFTER.get();
        if (next == null) CRAFTER.remove();
        else CRAFTER.set(next);
        return old;
    }

    private final ShapelessRecipe source;

    private PurificationEyeRecipe(ShapelessRecipe source) {
        super(source.getId(), source.getGroup(), source.category(),
                source.getResultItem(RegistryAccess.EMPTY), source.getIngredients());
        this.source = source;
    }

    @Override
    public boolean matches(CraftingContainer grid, Level world) {
        return super.matches(grid, world) && (world.isClientSide
                || (CRAFTER.get() instanceof ServerPlayer player && player.level() == world && unlocked(player)));
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return TYPE.get();
    }

    private static final class EyeSerializer implements RecipeSerializer<PurificationEyeRecipe> {
        private final ShapelessRecipe.Serializer vanilla = new ShapelessRecipe.Serializer();

        public PurificationEyeRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new PurificationEyeRecipe(vanilla.fromJson(id, json));
        }

        public PurificationEyeRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            return new PurificationEyeRecipe(vanilla.fromNetwork(id, buffer));
        }

        public void toNetwork(FriendlyByteBuf buffer, PurificationEyeRecipe recipe) {
            vanilla.toNetwork(buffer, recipe.source);
        }
    }
}
