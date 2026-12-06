package com.fracturesmp.forge;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class ModBlocks {

    public static final Identifier FORGE_ID = Identifier.fromNamespaceAndPath("fracturesmp", "forge");

    public static Block FORGE;
    public static Item FORGE_ITEM;

    private ModBlocks() {
    }

    /** Called once when the mod starts. */
    public static void register() {
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, FORGE_ID);
        FORGE = Registry.register(BuiltInRegistries.BLOCK, FORGE_ID,
                new ForgeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SMITHING_TABLE).noOcclusion().setId(blockKey)));

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, FORGE_ID);
        FORGE_ITEM = Registry.register(BuiltInRegistries.ITEM, FORGE_ID,
                new BlockItem(FORGE, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));

        ModBlockEntities.register();
    }
}