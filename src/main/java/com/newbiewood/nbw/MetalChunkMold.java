package com.newbiewood.nbw;

import net.dries007.tfc.common.component.fluid.FluidContainerInfo;
import net.dries007.tfc.common.component.mold.Mold;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * The {@link Mold} capability backing a {@link MetalChunkItem}. Behaves exactly like a mold's fluid +
 * heat container (dynamic melt point, heat capacity, drainability) but, unlike a reusable ceramic mold,
 * the chunk is consumed when its metal is drained: once empty, the stack is destroyed so no useless
 * empty chunk is left behind after a device pulls the fluid out.
 */
public class MetalChunkMold extends Mold {
    private final ItemStack stack;

    public MetalChunkMold(ItemStack stack, FluidContainerInfo containerInfo) {
        super(stack, containerInfo);
        this.stack = stack;
    }

    @Override
    public ItemStack getContainer() {
        // If all metal has been drained, the chunk has served its purpose and disappears.
        return getFluidInTank(0).isEmpty() ? ItemStack.EMPTY : stack;
    }

    /**
     * The crucible (and other TFC devices) drain items via
     * {@link net.dries007.tfc.common.fluids.FluidHelpers#transferExact(IFluidHandler, IFluidHandler, int)},
     * which casts the source to a plain {@link IFluidHandler} and therefore never calls
     * {@link #getContainer()}.  To ensure the empty chunk is removed from the slot, we hook
     * the last drain here: when all fluid has been extracted we shrink the stack to zero so the
     * inventory treats it as empty on the next tick.
     */
    @Override
    public FluidStack drainIgnoringTemperature(int maxDrain, IFluidHandler.FluidAction action) {
        final FluidStack result = super.drainIgnoringTemperature(maxDrain, action);
        if (action.execute() && getFluidInTank(0).isEmpty()) {
            stack.shrink(1);
        }
        return result;
    }
}
