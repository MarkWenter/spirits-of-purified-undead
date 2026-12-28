package dev.purifiedundead.church;

import dev.purifiedundead.PurifiedUndead;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ChurchContent {
    private static final String MOD = PurifiedUndead.MOD_ID;
    private static final String NAME = "white_church_ruins";
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(MOD, NAME);
    private static final DeferredRegister<StructureType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, MOD);
    private static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, MOD);
    private static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(Registries.BLOCK, MOD);
    public static final Supplier<StructureType<WhiteChurch>> TYPE =
            TYPES.register(NAME, () -> () -> WhiteChurch.CODEC);
    public static final Supplier<StructurePieceType> PIECE =
            PIECES.register(NAME, () -> ChurchPiece::new);
    public static final Supplier<Block> PEDESTAL =
            BLOCKS.register("vessel_pedestal", VesselPedestal::new);

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
        BLOCKS.register(bus);
    }

    private ChurchContent() {}
}
