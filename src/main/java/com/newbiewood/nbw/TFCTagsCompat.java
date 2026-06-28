package com.newbiewood.nbw;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * References to TerraFirmaCraft item tags this addon reads. Declaring them here avoids depending on
 * TFC's internal {@code TFCTags} class layout.
 */
public final class TFCTagsCompat {
    public static final TagKey<Item> FIRED_MOLDS = itemTag("fired_molds");
    public static final TagKey<Item> FIRED_VESSELS = itemTag("fired_vessels");

    private TFCTagsCompat() {}

    private static TagKey<Item> itemTag(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("tfc", path));
    }
}
