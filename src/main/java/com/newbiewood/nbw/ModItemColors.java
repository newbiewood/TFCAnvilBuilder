package com.newbiewood.nbw;

import net.minecraft.client.color.item.ItemColor;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Client-side per-metal tinting for the metal chunk. The chunk's texture is greyscale; layer 0
 * (tintIndex 0) is tinted with the stored fluid's render color so each metal looks distinct, reusing
 * the same color any TFC molten metal renders with.
 */
@EventBusSubscriber(modid = TFCAnvilBuilderMod.MODID, value = Dist.CLIENT)
public final class ModItemColors {
    private ModItemColors() {}

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        final ItemColor chunkColor = (stack, tintIndex) -> {
            if (tintIndex != 0) {
                return 0xFFFFFFFF;
            }
            final FluidStack metal = MetalChunkItem.getMetal(stack);
            if (metal.isEmpty()) {
                return 0xFFFFFFFF;
            }
            final Fluid fluid = metal.getFluid();
            final int tint = IClientFluidTypeExtensions.of(fluid).getTintColor();
            // Fluid tints may omit full alpha; force opaque so the lump isn't see-through.
            return 0xFF000000 | (tint & 0x00FFFFFF);
        };
        event.register(chunkColor, ModItems.METAL_CHUNK.get());
    }
}
