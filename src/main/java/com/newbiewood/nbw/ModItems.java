package com.newbiewood.nbw;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TFCAnvilBuilderMod.MODID);

    public static final int UNFINISHED_ANVIL_STAGES = 6;

    public static final List<String> ANVIL_METALS = List.of(
        "copper", "bronze", "bismuth_bronze", "black_bronze",
        "wrought_iron", "steel", "black_steel", "blue_steel", "red_steel"
    );

    public static final Map<String, List<DeferredItem<Item>>> UNFINISHED_ANVILS = new LinkedHashMap<>();

    /** Metal lump recovered from smashing a mold/vessel that holds solidified metal. */
    public static final DeferredItem<MetalChunkItem> METAL_CHUNK =
        ITEMS.register("metal_chunk", () -> new MetalChunkItem(new Item.Properties()));

    static {
        for (String metal : ANVIL_METALS) {
            final List<DeferredItem<Item>> stages = new ArrayList<>(UNFINISHED_ANVIL_STAGES);
            for (int stage = 1; stage <= UNFINISHED_ANVIL_STAGES; stage++) {
                stages.add(ITEMS.registerSimpleItem("unfinished_anvil_" + metal + "_" + stage, new Item.Properties()));
            }
            UNFINISHED_ANVILS.put(metal, stages);
        }
    }

    private ModItems() {}

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
