package com.newbiewood.nbw;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.dries007.tfc.common.capabilities.ItemCapabilities;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(TFCAnvilBuilderMod.MODID)
public class TFCAnvilBuilderMod {
    public static final String MODID = "tfc_anvil_builder";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);

    private static final ResourceKey<net.minecraft.world.item.CreativeModeTab> TFC_METAL_TAB =
        ResourceKey.create(Registries.CREATIVE_MODE_TAB, ResourceLocation.parse("tfc:metals"));

    public TFCAnvilBuilderMod(IEventBus modEventBus, ModContainer modContainer) {
        ITEMS.register(modEventBus);
        ModItems.register(modEventBus);
        modEventBus.addListener(this::addCreative);
        modEventBus.addListener(this::registerCapabilities);

        // The pottery-smashing logic listens to game (NeoForge) bus events.
        NeoForge.EVENT_BUS.register(PotterySmashHandler.class);
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        // Expose the same MOLD + FLUID capabilities a real TFC mold has. This gives the chunk dynamic,
        // fluid-derived behaviour for free: a melt point from the metal's FluidHeat, an isMolten() check,
        // correct heat capacity, and drainability so it can be re-melted in TFC devices.
        event.registerItem(ItemCapabilities.MOLD,
            (stack, ctx) -> new MetalChunkMold(stack, (MetalChunkItem) stack.getItem()),
            ModItems.METAL_CHUNK.get());
        event.registerItem(Capabilities.FluidHandler.ITEM,
            (stack, ctx) -> new MetalChunkMold(stack, (MetalChunkItem) stack.getItem()),
            ModItems.METAL_CHUNK.get());
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == TFC_METAL_TAB) {
            ModItems.UNFINISHED_ANVILS.values().forEach(stages ->
                stages.forEach(item -> event.accept(item.get())));
            // Show an empty chunk for reference (real ones carry metal via components).
            event.accept(new ItemStack(ModItems.METAL_CHUNK.get()));
        }
    }
}

