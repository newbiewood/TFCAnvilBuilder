package com.newbiewood.nbw;

import java.util.List;

import net.dries007.tfc.common.component.TFCComponents;
import net.dries007.tfc.common.component.fluid.FluidComponent;
import net.dries007.tfc.common.component.fluid.FluidContainerInfo;
import net.dries007.tfc.common.component.heat.HeatCapability;
import net.dries007.tfc.common.component.heat.HeatComponent;
import net.dries007.tfc.common.component.heat.IHeat;
import net.dries007.tfc.common.component.mold.IMold;
import net.dries007.tfc.config.TFCConfig;
import net.dries007.tfc.util.data.FluidHeat;
import net.dries007.tfc.util.tooltip.Tooltips;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * A lump of metal recovered when a ceramic mold or vessel containing solidified metal is smashed.
 *
 * <p>The amount and type of metal are stored on the stack via TFC's {@link TFCComponents#FLUID}
 * component (a {@link FluidStack} naming the molten-metal fluid and an amount in mB). It also carries
 * TFC's {@link TFCComponents#HEAT} component so the lump retains the temperature it was recovered at
 * and behaves like any other heatable TFC item.
 *
 * <p>Because it exposes a standard fluid handler capability (registered in {@link ModItems}), the lump
 * can be re-melted in TFC devices that drain item fluid handlers.
 *
 * <p>The item is dyed per-metal client-side; see {@code ModItemColors}.
 */
public class MetalChunkItem extends Item implements FluidContainerInfo {
    /** Generous capacity so a chunk can hold a full mold/vessel's worth of metal (vessel holds up to ~3000mB). */
    private static final int CAPACITY = 12000;

    public MetalChunkItem(Properties properties) {
        super(properties
                .stacksTo(1)
                .component(TFCComponents.HEAT, HeatComponent.of(HeatCapability.POTTERY_HEAT_CAPACITY))
                .component(TFCComponents.FLUID, FluidComponent.EMPTY));
    }

    // --- FluidContainerInfo: lets the registered fluid handler drain this chunk (re-melt in TFC devices) ---

    @Override
    public boolean canContainFluid(Fluid input) {
        return true; // any molten metal
    }

    @Override
    public int fluidCapacity() {
        return CAPACITY;
    }

    /** Builds a chunk stack holding the given molten-metal fluid (type + mB) at the given temperature. */
    public static ItemStack create(FluidStack metal, float temperature) {
        final ItemStack stack = new ItemStack(ModItems.METAL_CHUNK.get());
        stack.set(TFCComponents.FLUID, new FluidComponent(metal.copy()));
        final IHeat heat = HeatCapability.get(stack);
        if (heat != null) {
            // Heat capacity scales with the contained metal, mirroring TFC's Mold so the melt point
            // (from the fluid's FluidHeat) and heating/cooling behave like a real mold's contents.
            final FluidHeat fluidHeat = FluidHeat.getOrUnknown(metal);
            heat.setHeatCapacity(HeatCapability.POTTERY_HEAT_CAPACITY + fluidHeat.heatCapacity(metal.getAmount()));
            heat.setTemperature(temperature);
        }
        return stack;
    }

    /** The molten-metal fluid (type + amount in mB) stored on this chunk, or empty. */
    public static FluidStack getMetal(ItemStack stack) {
        final FluidComponent fluid = stack.get(TFCComponents.FLUID);
        return fluid == null ? FluidStack.EMPTY : fluid.content();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        final FluidStack metal = getMetal(stack);
        if (!metal.isEmpty()) {
            tooltip.add(Tooltips.fluidUnitsAndCapacityOf(metal, fluidCapacity()));
            final IMold mold = stack.getCapability(net.dries007.tfc.common.capabilities.ItemCapabilities.MOLD);
            if (mold != null) {
                tooltip.add(Tooltips.moltenOrSolid(mold.isMolten()));
            }
            // Melting point of the contained metal
            final FluidHeat fluidHeat = FluidHeat.getOrUnknown(metal);
            tooltip.add(TFCConfig.CLIENT.heatTooltipStyle.get().formatRange(fluidHeat.meltTemperature()));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
