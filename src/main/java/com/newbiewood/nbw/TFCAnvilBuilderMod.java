package com.newbiewood.nbw;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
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
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == TFC_METAL_TAB) {
            ModItems.UNFINISHED_ANVILS.values().forEach(stages ->
                stages.forEach(item -> event.accept(item.get())));
        }
    }
}
