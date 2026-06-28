package com.newbiewood.nbw;

import net.dries007.tfc.common.capabilities.ItemCapabilities;
import net.dries007.tfc.common.component.mold.IMold;
import net.dries007.tfc.common.component.mold.Vessel;
import net.dries007.tfc.common.recipes.CastingRecipe;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Makes fired ceramic molds and small vessels shatter when they hit the ground hard as dropped items
 * (ported in spirit from TerraFirmaCraft Plus' {@code EntityItemTFC} / {@code ISmashable}). On shatter:
 *
 * <ul>
 *   <li><b>Mold</b>: molten metal is lost; solidified-but-not-full drops a {@link MetalChunkItem};
 *       solidified-and-full drops the {@link CastingRecipe} product (ingot/tool head/...).</li>
 *   <li><b>Vessel</b>: drops its stored items; molten metal is lost; solidified metal drops a chunk.</li>
 * </ul>
 *
 * Targeting uses TFC's {@code tfc:fired_molds} / {@code tfc:fired_vessels} item tags so only fired
 * (ceramic) pottery is affected. Registered on the NeoForge game bus from {@link TFCAnvilBuilderMod}.
 */
public final class PotterySmashHandler {
    /** Downward speed (blocks/tick) the item must be travelling when it lands to shatter. Matches TFC+'s -0.2. */
    private static final double SMASH_SPEED = 0.2;

    private PotterySmashHandler() {}

    /** Tracks each tracked item entity's downward speed on the previous tick (landing zeroes the current one). */
    private static final Map<ItemEntity, Double> PREV_FALL = Collections.synchronizedMap(new WeakHashMap<>());

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ItemEntity item)) {
            return;
        }
        final Level level = item.level();
        if (level.isClientSide()) {
            return;
        }
        final ItemStack stack = item.getItem();
        if (!isSmashable(stack)) {
            return;
        }

        final double prevFall = PREV_FALL.getOrDefault(item, 0.0);
        // Landed this tick (onGround) after falling fast enough last tick -> shatter.
        if (item.onGround() && prevFall < -SMASH_SPEED) {
            PREV_FALL.remove(item);
            smash(level, item, stack);
            return;
        }
        PREV_FALL.put(item, item.getDeltaMovement().y);
    }

    /** True for fired ceramic molds and small vessels (TFC tags), the only droppable pottery that shatters. */
    private static boolean isSmashable(ItemStack stack) {
        return stack.is(TFCTagsCompat.FIRED_MOLDS) || stack.is(TFCTagsCompat.FIRED_VESSELS);
    }

    private static void smash(Level level, ItemEntity item, ItemStack stack) {
        final double x = item.getX(), y = item.getY(), z = item.getZ();

        if (stack.is(TFCTagsCompat.FIRED_VESSELS)) {
            smashVessel(level, x, y, z, stack);
        } else {
            smashMold(level, x, y, z, stack);
        }

        level.playSound(null, x, y, z, SoundEvents.DECORATED_POT_SHATTER, SoundSource.BLOCKS, 1.0f, 1.0f);
        item.discard();
    }

    // --- Mold ---
    private static void smashMold(Level level, double x, double y, double z, ItemStack stack) {
        final IMold mold = stack.getCapability(ItemCapabilities.MOLD);
        if (mold == null) {
            return;
        }
        final FluidStack fluid = mold.getFluidInTank(0);
        if (fluid.isEmpty()) {
            return; // empty mold: nothing to drop
        }
        if (mold.isMolten()) {
            return; // still liquid: contents are lost, only the mold breaks
        }

        // Solidified. If the mold is full, a casting recipe yields the finished product.
        final CastingRecipe recipe = CastingRecipe.get(mold);
        if (recipe != null && fluid.getAmount() >= mold.getTankCapacity(0)) {
            final ItemStack result = recipe.assemble(mold);
            if (!result.isEmpty()) {
                dropStack(level, x, y, z, result);
                return;
            }
        }
        // Otherwise (not full, or no recipe) drop a metal chunk holding what was inside.
        dropStack(level, x, y, z, MetalChunkItem.create(fluid, mold.getTemperature()));
    }

    // --- Small vessel ---
    private static void smashVessel(Level level, double x, double y, double z, ItemStack stack) {
        final Vessel vessel = Vessel.get(stack);
        if (vessel == null) {
            return;
        }
        // Drop any solid items stored inside.
        for (int slot = 0; slot < vessel.getSlots(); slot++) {
            final ItemStack content = vessel.getStackInSlot(slot);
            if (!content.isEmpty()) {
                dropStack(level, x, y, z, content.copy());
            }
        }
        // Handle any melted alloy: liquid is lost, solidified yields a chunk.
        final FluidStack fluid = vessel.getFluidInTank(0);
        if (!fluid.isEmpty() && !vessel.isMolten()) {
            dropStack(level, x, y, z, MetalChunkItem.create(fluid, vessel.getTemperature()));
        }
    }

    private static void dropStack(Level level, double x, double y, double z, ItemStack stack) {
        final ItemEntity drop = new ItemEntity(level, x, y, z, stack);
        drop.setDefaultPickUpDelay();
        level.addFreshEntity(drop);
    }
}

