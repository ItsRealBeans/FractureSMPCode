package com.fracturesmp.forge;

import com.fracturesmp.FractureSMP;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

public final class ModItems {

    public static final Item COMPACTED_BLAZE_ROD = item("compacted_blaze_rod");
    public static final Item COMPACTED_BREEZE_ROD = item("compacted_breeze_rod");
    public static final Item COMPACTED_REDSTONE_BLOCK = item("compacted_redstone_block");
    public static final Item COMPACTED_ECHO_SHARD = item("compacted_echo_shard");
    public static final Item COMPACTED_IRON_INGOT = item("compacted_iron_ingot");
    public static final Item COMPACTED_COPPER_BLOCK = item("compacted_copper_block");
    public static final Item COMPACTED_GOLD_BLOCK = item("compacted_gold_block");
    public static final Item COMPACTED_OBSIDIAN_BLOCK = item("compacted_obsidian_block");

    private ModItems() {
    }

    private static Item item(String name) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath(FractureSMP.MOD_ID, name));
        return Registry.register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().setId(key)));
    }

    /** Calling this loads the class, which registers the items above. */
    public static void register() {
    }
}